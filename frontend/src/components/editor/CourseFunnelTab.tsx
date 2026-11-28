import QuizOutlined from '@mui/icons-material/QuizOutlined';
import ArticleOutlined from '@mui/icons-material/ArticleOutlined';
import { Alert, Box, Paper, Stack, Typography } from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import { dashboardApi } from '../../api/dashboard';
import { formatDuration, plural } from '../../lib/format';
import { useSubscription } from '../../realtime/RealtimeProvider';
import { tokens } from '../../theme/theme';
import type { CourseFunnel, FunnelStep } from '../../types/dashboard';
import { ErrorState, Loading } from '../QueryState';
import { StatGrid, StatTile } from '../dashboard/StatTile';

const percent = (part: number, whole: number) => (whole === 0 ? 0 : Math.round((part / whole) * 100));

/**
 * "Statistiques" tab of the course editor: lesson by lesson, how many learners got there, finished it,
 * and stopped there. The step that loses the most learners is pointed out above the list.
 */
export function CourseFunnelTab({ courseId }: { courseId: number }) {
  const funnel = useQuery({ queryKey: ['course-funnel', courseId], queryFn: () => dashboardApi.courseFunnel(courseId) });
  useSubscription(`/topic/courses/${courseId}/activity`, () => void funnel.refetch());

  if (funnel.isLoading) return <Loading />;
  if (funnel.isError) return <ErrorState error={funnel.error} onRetry={() => funnel.refetch()} />;
  if (!funnel.data) return null;
  const data = funnel.data;

  if (data.enrolled === 0) {
    return (
      <Paper variant="outlined" sx={{ p: 3 }}>
        <Typography variant="h4" component="p" sx={{ mb: 1 }}>
          Pas encore de statistiques
        </Typography>
        <Typography color="text.secondary">
          Dès les premières inscriptions, vous verrez ici, leçon par leçon, où vos apprenants avancent et où ils s'arrêtent.
        </Typography>
      </Paper>
    );
  }

  const worst = biggestDrop(data);
  return (
    <Box sx={{ maxWidth: 960 }}>
      <StatGrid columns={3}>
        <StatTile label="Inscrits" value={data.enrolled} />
        <StatTile label="Ont terminé le cours" value={data.finished} detail={`${percent(data.finished, data.enrolled)} % des inscrits`} />
        <StatTile
          label="Ont décroché"
          value={data.inactive}
          detail={`sans activité depuis ${data.inactiveAfterDays} jours, cours non terminé`}
        />
      </StatGrid>

      {worst && (
        <Alert severity="warning" sx={{ mt: 3 }} data-testid="funnel-worst">
          Le plus fort décrochage se situe à <strong>{worst.step.title}</strong> : {plural(worst.lost, 'apprenant')} de moins
          que l'étape précédente. Une leçon trop longue ou un quiz trop difficile ? C'est l'endroit à revoir en premier.
        </Alert>
      )}

      <Paper variant="outlined" sx={{ mt: 3, p: { xs: 2, sm: 2.5 } }}>
        <Typography variant="h5" component="h2" sx={{ mb: 0.5 }}>
          Parcours des apprenants
        </Typography>
        <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
          Barre claire : apprenants arrivés à l'étape. Barre foncée : l'ont terminée (quiz réussi).
        </Typography>
        <Box component="ol" sx={{ listStyle: 'none', p: 0, m: 0 }} data-testid="funnel-steps">
          {data.steps.map((step, index) => (
            <StepRow
              key={`${step.kind}-${step.id}`}
              step={step}
              enrolled={data.enrolled}
              moduleHeading={index === 0 || data.steps[index - 1].moduleTitle !== step.moduleTitle ? step.moduleTitle : null}
              highlighted={worst?.step === step}
            />
          ))}
        </Box>
      </Paper>
    </Box>
  );
}

function StepRow({ step, enrolled, moduleHeading, highlighted }: { step: FunnelStep; enrolled: number; moduleHeading: string | null; highlighted: boolean }) {
  const reached = percent(step.reached, enrolled);
  const completed = percent(step.completed, enrolled);
  const Icon = step.kind === 'QUIZ' ? QuizOutlined : ArticleOutlined;
  return (
    <Box component="li" sx={{ '&:not(:last-of-type)': { mb: 1.5 } }}>
      {moduleHeading && (
        <Typography variant="overline" component="p" color="text.secondary" sx={{ mt: 1, display: 'block' }}>
          {moduleHeading}
        </Typography>
      )}
      <Box
        sx={{
          display: 'grid',
          gridTemplateColumns: { xs: '1fr', md: 'minmax(180px, 2fr) 3fr' },
          gap: { xs: 0.75, md: 2 },
          alignItems: 'center',
          p: 1,
          mx: -1,
          borderRadius: 1,
          bgcolor: highlighted ? 'action.hover' : 'transparent',
        }}
      >
        <Stack direction="row" spacing={1} sx={{ alignItems: 'center', minWidth: 0 }}>
          <Icon fontSize="small" sx={{ color: 'text.secondary' }} aria-hidden />
          <Typography sx={{ fontWeight: 600, overflowWrap: 'anywhere' }}>
            {step.kind === 'QUIZ' && 'Quiz : '}
            {step.title}
          </Typography>
        </Stack>
        <Box>
          <Box aria-hidden sx={{ position: 'relative', height: 14, borderRadius: 7, bgcolor: 'action.selected', overflow: 'hidden' }}>
            <Box sx={{ position: 'absolute', inset: 0, width: `${reached}%`, bgcolor: 'primary.light', opacity: 0.55, borderRadius: 7 }} />
            <Box sx={{ position: 'absolute', inset: 0, width: `${completed}%`, bgcolor: 'primary.main', borderRadius: 7 }} />
          </Box>
          <Stack direction="row" useFlexGap sx={{ flexWrap: 'wrap', columnGap: 2, rowGap: 0.25, mt: 0.5 }}>
            <Typography variant="body2">
              {step.reached} arrivés ({reached} %) · {step.completed} {step.kind === 'QUIZ' ? 'réussi' : 'terminé'}
              {step.completed > 1 ? 's' : ''}
            </Typography>
            {step.averageSeconds !== null && (
              <Typography variant="body2" color="text.secondary">
                {formatDuration(step.averageSeconds)} en moyenne
              </Typography>
            )}
            {step.stoppedHere > 0 && (
              <Typography variant="body2" sx={{ fontWeight: 600, color: (t) => (t.palette.mode === 'dark' ? tokens.saffron : '#8A5A00') }}>
                {step.stoppedHere} {step.stoppedHere > 1 ? 'se sont arrêtés' : "s'est arrêté"} ici
              </Typography>
            )}
          </Stack>
        </Box>
      </Box>
    </Box>
  );
}

/** The step reached by the most fewer learners than the one before it (the first step is compared with all enrollees). */
function biggestDrop(data: CourseFunnel): { step: FunnelStep; lost: number } | null {
  let best: { step: FunnelStep; lost: number } | null = null;
  let previous = data.enrolled;
  for (const step of data.steps) {
    const lost = previous - step.reached;
    if (lost > 0 && (!best || lost > best.lost)) best = { step, lost };
    previous = step.reached;
  }
  return best;
}

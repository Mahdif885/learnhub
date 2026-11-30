import Add from '@mui/icons-material/Add';
import AutoAwesome from '@mui/icons-material/AutoAwesome';
import ChevronRight from '@mui/icons-material/ChevronRight';
import EditNoteOutlined from '@mui/icons-material/EditNoteOutlined';
import EventOutlined from '@mui/icons-material/EventOutlined';
import PersonOffOutlined from '@mui/icons-material/PersonOffOutlined';
import QuestionAnswerOutlined from '@mui/icons-material/QuestionAnswerOutlined';
import { visuallyHidden } from '../../lib/a11y';
import {
  Box,
  Button,
  Link,
  Paper,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Typography,
} from '@mui/material';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useEffect, useRef, type ReactNode } from 'react';
import { Link as RouterLink } from 'react-router-dom';
import { dashboardApi } from '../../api/dashboard';
import { qaApi } from '../../api/qa';
import { formatAppointment, formatDate, formatPercent, formatPrice, formatRelative, plural } from '../../lib/format';
import { usePaymentConfig } from '../../lib/usePaymentConfig';
import { tokens } from '../../theme/theme';
import { useSubscription } from '../../realtime/RealtimeProvider';
import type { TrainerDashboard as TrainerDashboardData } from '../../types/dashboard';
import { StatusChip } from '../course/CourseChips';
import { LiveClassJoinButton } from '../liveclass/LiveClassJoinButton';
import { ErrorState, Loading } from '../QueryState';
import { NotificationFeed } from './NotificationFeed';
import { StatGrid, StatTile } from './StatTile';
import { WeeklyBarChart } from './WeeklyBarChart';

const pct = (value: number | null) => (value === null ? '–' : formatPercent(value));

/** Refreshes the dashboard when something happens in one of the courses (lesson completed, quiz sent...). */
function CourseActivityListener({ courseId, onActivity }: { courseId: number; onActivity: () => void }) {
  useSubscription(`/topic/courses/${courseId}/activity`, onActivity);
  return null;
}

/** Trainer home: shortcuts, what is waiting for them, how the courses are doing, who needs a nudge. */
export function TrainerDashboard({ firstName }: { firstName: string }) {
  const dashboard = useQuery({ queryKey: ['trainer-dashboard'], queryFn: dashboardApi.trainer });
  const config = usePaymentConfig();
  const totals = dashboard.data?.totals;

  return (
    <Box sx={{ maxWidth: 1150 }}>
      <Paper
        sx={{
          p: { xs: 3, md: 4 },
          mb: 3,
          borderRadius: '20px',
          color: '#F4F7F6',
          background: `linear-gradient(135deg, ${tokens.ink} 0%, #1D4A3C 65%, ${tokens.green} 100%)`,
          position: 'relative',
          overflow: 'hidden',
        }}
      >
        <Box
          aria-hidden
          sx={{ position: 'absolute', right: -70, bottom: -90, width: 260, height: 260, borderRadius: '50%', border: `30px solid ${tokens.saffron}`, opacity: 0.15 }}
        />
        <Box sx={{ position: 'relative' }}>
          <Typography sx={{ color: tokens.saffron, fontWeight: 700, letterSpacing: '0.08em', textTransform: 'uppercase', fontSize: '0.8rem' }}>
            Espace formateur
          </Typography>
          <Typography variant="h2" component="h1" data-testid="dashboard-title" sx={{ color: 'inherit', mb: 0.5 }}>
            Bonjour {firstName}
          </Typography>
          <Typography sx={{ color: 'rgba(244,247,246,0.75)' }}>Vos cours et vos apprenants, mis à jour en direct.</Typography>
          <Stack component="nav" aria-label="Raccourcis" direction="row" spacing={1.5} sx={{ mt: 2.5, flexWrap: 'wrap', rowGap: 1.5 }}>
            <Button variant="contained" color="secondary" startIcon={<Add />} component={RouterLink} to="/studio?new=1" data-testid="shortcut-new-course">
              Nouveau cours
            </Button>
            <Button
              variant="outlined"
              startIcon={<AutoAwesome />}
              component={RouterLink}
              to="/studio/new-with-ai"
              data-testid="shortcut-ai-course"
              sx={{ color: '#F4F7F6', borderColor: 'rgba(244,247,246,0.6)', '&:hover': { borderColor: '#F4F7F6', bgcolor: 'rgba(244,247,246,0.08)' } }}
            >
              Créer avec l'IA
            </Button>
            <Button
              variant="outlined"
              startIcon={<QuestionAnswerOutlined />}
              component={RouterLink}
              to="/studio/questions"
              data-testid="shortcut-questions"
              sx={{ color: '#F4F7F6', borderColor: 'rgba(244,247,246,0.6)', '&:hover': { borderColor: '#F4F7F6', bgcolor: 'rgba(244,247,246,0.08)' } }}
            >
              Questions
            </Button>
          </Stack>
          {totals && (
            <Box
              component="dl"
              sx={{ m: 0, mt: 3.5, display: 'grid', gridTemplateColumns: { xs: '1fr', sm: 'repeat(3, auto)' }, justifyContent: 'start', columnGap: 7, rowGap: 2 }}
            >
              <Headline label="Apprenants" value={String(totals.learners)} />
              <Headline label="Cours publiés" value={`${totals.publishedCourses} / ${totals.courses}`} />
              <Headline label="Ventes" value={formatPrice(totals.revenueCents, config.data?.currency)} />
            </Box>
          )}
        </Box>
      </Paper>

      {dashboard.isLoading && <Loading />}
      {dashboard.isError && <ErrorState error={dashboard.error} onRetry={() => dashboard.refetch()} />}
      {dashboard.data && (
        <>
          {dashboard.data.totals.courses > 0 && <TodoPanel data={dashboard.data} />}
          <TrainerDashboardContent data={dashboard.data} />
        </>
      )}
    </Box>
  );
}

function Headline({ label, value }: { label: string; value: string }) {
  // dt before dd in the markup, the figure above its label on screen
  return (
    <Box sx={{ display: 'flex', flexDirection: 'column-reverse' }}>
      <Box component="dt" sx={{ color: 'rgba(244,247,246,0.75)', fontSize: '0.9rem' }}>
        {label}
      </Box>
      <Box component="dd" sx={{ m: 0, fontFamily: '"Bricolage Grotesque", sans-serif', fontWeight: 700, fontSize: { xs: '1.8rem', md: '2.2rem' }, lineHeight: 1.15 }}>
        {value}
      </Box>
    </Box>
  );
}

/**
 * "À faire": what is waiting for the trainer, most pressing first. Classes to come, learner questions without an
 * answer, drafts to finish, learners to nudge. Says so when nothing is waiting.
 */
function TodoPanel({ data }: { data: TrainerDashboardData }) {
  const questions = useQuery({ queryKey: ['questions-inbox', false], queryFn: () => qaApi.inbox(true) });
  const drafts = data.courses.filter((c) => c.status === 'DRAFT');
  const unanswered = questions.data ?? [];
  const nothing = data.upcomingClasses.length === 0 && unanswered.length === 0 && drafts.length === 0 && data.inactiveLearners.length === 0;

  return (
    <Paper variant="outlined" component="section" aria-labelledby="trainer-todo" sx={{ p: { xs: 2, sm: 2.5 }, mb: 3 }} data-testid="trainer-todo">
      <Typography variant="h5" component="h2" id="trainer-todo" sx={{ mb: 1 }}>
        À faire
      </Typography>
      {nothing ? (
        <Typography color="text.secondary">Rien ne vous attend pour le moment : pas de question en attente, pas de brouillon à terminer.</Typography>
      ) : (
        <Box component="ul" sx={{ listStyle: 'none', m: 0, p: 0 }}>
          {data.upcomingClasses.slice(0, 3).map((c) => (
            <TodoItem key={`class-${c.id}`} icon={<EventOutlined />} title={`Classe virtuelle : ${c.title}`} detail={`${c.courseTitle} · ${formatAppointment(c.startsAt)}`}>
              <LiveClassJoinButton liveClass={c} host />
            </TodoItem>
          ))}
          {unanswered.length > 0 && (
            <TodoItem
              icon={<QuestionAnswerOutlined />}
              title={`${plural(unanswered.length, 'question')} sans réponse`}
              detail={`La plus récente : « ${unanswered[0].title} », ${formatRelative(unanswered[0].createdAt)}`}
            >
              <Button size="small" component={RouterLink} to="/studio/questions" endIcon={<ChevronRight />}>
                Répondre
              </Button>
            </TodoItem>
          )}
          {drafts.slice(0, 3).map((c) => (
            <TodoItem key={`draft-${c.id}`} icon={<EditNoteOutlined />} title={`Brouillon à terminer : ${c.title}`} detail="La liste « Prêt à publier ? » indique ce qui manque.">
              <Button size="small" component={RouterLink} to={`/studio/courses/${c.id}`} endIcon={<ChevronRight />} aria-label={`Continuer le brouillon ${c.title}`}>
                Continuer
              </Button>
            </TodoItem>
          ))}
          {data.inactiveLearners.length > 0 && (
            <TodoItem
              icon={<PersonOffOutlined />}
              title={`${plural(data.inactiveLearners.length, 'apprenant')} à relancer`}
              detail="Sans activité depuis plus de 7 jours dans un cours non terminé."
            >
              <Button size="small" href="#a-relancer" endIcon={<ChevronRight />}>
                Voir la liste
              </Button>
            </TodoItem>
          )}
        </Box>
      )}
    </Paper>
  );
}

function TodoItem({ icon, title, detail, children }: { icon: ReactNode; title: string; detail: string; children: ReactNode }) {
  return (
    <Stack
      component="li"
      direction={{ xs: 'column', sm: 'row' }}
      spacing={{ xs: 1, sm: 2 }}
      sx={{ py: 1.25, alignItems: { sm: 'center' }, '&:not(:last-of-type)': { borderBottom: 1, borderColor: 'divider' } }}
    >
      <Stack direction="row" spacing={1.5} sx={{ flex: 1, minWidth: 0, alignItems: 'flex-start' }}>
        <Box aria-hidden sx={{ color: 'primary.main', display: 'inline-flex', mt: '2px' }}>
          {icon}
        </Box>
        <Box sx={{ minWidth: 0 }}>
          <Typography sx={{ fontWeight: 600, overflowWrap: 'anywhere' }}>{title}</Typography>
          <Typography variant="body2" color="text.secondary" sx={{ overflowWrap: 'anywhere' }}>
            {detail}
          </Typography>
        </Box>
      </Stack>
      <Stack direction="row" spacing={1} sx={{ flexShrink: 0, alignItems: 'center', flexWrap: 'wrap', rowGap: 0.5, pl: { xs: 4.5, sm: 0 } }}>
        {children}
      </Stack>
    </Stack>
  );
}

/**
 * Shared with the admin dashboard, which shows every course and has its own totals and charts
 * ({@code courseTablesOnly}).
 */
export function TrainerDashboardContent({
  data,
  courseTablesOnly = false,
}: {
  data: TrainerDashboardData;
  courseTablesOnly?: boolean;
}) {
  const queryClient = useQueryClient();
  const timer = useRef<ReturnType<typeof setTimeout> | undefined>(undefined);
  useEffect(() => () => clearTimeout(timer.current), []);
  // Several events can arrive together (quiz sent + course completed): refresh once.
  const refresh = () => {
    clearTimeout(timer.current);
    timer.current = setTimeout(() => void queryClient.invalidateQueries({ queryKey: ['trainer-dashboard'] }), 800);
  };
  const t = data.totals;

  if (t.courses === 0) {
    return (
      <Paper variant="outlined" sx={{ p: 3 }}>
        <Typography variant="h4" component="p" sx={{ mb: 1 }}>
          Créez votre premier cours
        </Typography>
        <Typography color="text.secondary" sx={{ mb: 2 }}>
          Les statistiques de vos cours et de vos apprenants s'afficheront ici.
        </Typography>
        <Stack direction="row" spacing={1.5} sx={{ flexWrap: 'wrap', rowGap: 1 }}>
          <Button variant="contained" component={RouterLink} to="/studio?new=1">
            Nouveau cours
          </Button>
          <Button component={RouterLink} to="/studio/new-with-ai">
            Créer avec l'IA
          </Button>
        </Stack>
      </Paper>
    );
  }

  return (
    <>
      {data.courses.map((c) => (
        <CourseActivityListener key={c.id} courseId={c.id} onActivity={refresh} />
      ))}

      {!courseTablesOnly && (
        <StatGrid columns={4}>
          <StatTile label="Inscriptions" value={t.enrollments} detail={`${plural(t.learners, 'apprenant')}`} />
          <StatTile label="Progression moyenne" value={pct(t.averageProgress)} />
          <StatTile label="Cours terminés" value={t.completions} />
          <StatTile label="Quiz réussis" value={pct(t.quizPassRate)} detail="des tentatives" />
        </StatGrid>
      )}

      {!courseTablesOnly && (
        <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', lg: '3fr 2fr' }, gap: 3, mt: 3, alignItems: 'start' }}>
          <Paper variant="outlined" sx={{ p: { xs: 2, sm: 2.5 } }}>
            <WeeklyBarChart title="Inscriptions par semaine" unit="inscriptions" data={data.enrollmentsPerWeek} />
          </Paper>
          <NotificationFeed limit={6} />
        </Box>
      )}

      <Typography variant="h4" component="h2" sx={{ mt: 4, mb: 2 }}>
        {courseTablesOnly ? 'Tous les cours' : 'Vos cours'}
      </Typography>
      <TableContainer component={Paper} variant="outlined">
        <Table size="small" aria-label="Statistiques par cours">
          <TableHead>
            <TableRow>
              <TableCell>Cours</TableCell>
              <TableCell align="right">Inscrits</TableCell>
              <TableCell align="right">Actifs 7 j</TableCell>
              <TableCell align="right">Progression moy.</TableCell>
              <TableCell align="right">Terminé</TableCell>
              <TableCell align="right">Quiz réussis</TableCell>
              <TableCell sx={{ position: 'relative' }}>
                <Box component="span" sx={visuallyHidden}>Statistiques</Box>
              </TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {data.courses.map((c) => (
              <TableRow key={c.id} hover>
                <TableCell>
                  <Stack direction="row" spacing={1} sx={{ alignItems: 'center' }}>
                    <Link component={RouterLink} to={`/studio/courses/${c.id}?tab=learners`} sx={{ fontWeight: 600 }}>
                      {c.title}
                    </Link>
                    {c.status !== 'PUBLISHED' && <StatusChip status={c.status} />}
                  </Stack>
                </TableCell>
                <TableCell align="right">{c.enrollments}</TableCell>
                <TableCell align="right">{c.activeLast7Days}</TableCell>
                <TableCell align="right">{pct(c.averageProgress)}</TableCell>
                <TableCell align="right">{pct(c.completionRate)}</TableCell>
                <TableCell align="right">{pct(c.quizPassRate)}</TableCell>
                <TableCell align="right">
                  <Link component={RouterLink} to={`/studio/courses/${c.id}?tab=stats`} aria-label={`Statistiques du cours ${c.title}`} sx={{ whiteSpace: 'nowrap' }}>
                    Statistiques
                  </Link>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </TableContainer>

      <Typography variant="h4" component="h2" id="a-relancer" sx={{ mt: 4, mb: 0.5, scrollMarginTop: 80 }}>
        Apprenants à relancer
      </Typography>
      <Typography color="text.secondary" sx={{ mb: 2 }}>
        Inscrits à un cours non terminé, sans activité depuis plus de 7 jours.
      </Typography>
      {data.inactiveLearners.length === 0 ? (
        <Typography color="text.secondary">Personne pour le moment : tous vos apprenants sont actifs.</Typography>
      ) : (
        <TableContainer component={Paper} variant="outlined">
          <Table size="small" aria-label="Apprenants inactifs">
            <TableHead>
              <TableRow>
                <TableCell>Apprenant</TableCell>
                <TableCell>Cours</TableCell>
                <TableCell align="right">Progression</TableCell>
                <TableCell>Dernière visite</TableCell>
                <TableCell sx={{ position: 'relative' }}>
                  <Box component="span" sx={visuallyHidden}>Actions</Box>
                </TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {data.inactiveLearners.map((l) => (
                <TableRow key={`${l.learnerEmail}-${l.courseId}`}>
                  <TableCell>{l.learnerName}</TableCell>
                  <TableCell>{l.courseTitle}</TableCell>
                  <TableCell align="right">{formatPercent(l.progressPercent)}</TableCell>
                  <TableCell>{l.lastAccessedAt ? formatDate(l.lastAccessedAt) : 'Jamais'}</TableCell>
                  <TableCell align="right">
                    <Button
                      size="small"
                      href={`mailto:${l.learnerEmail}?subject=${encodeURIComponent(`Votre cours « ${l.courseTitle} »`)}`}
                    >
                      Écrire
                    </Button>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </TableContainer>
      )}
    </>
  );
}

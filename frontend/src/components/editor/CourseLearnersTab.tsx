import {
  Box,
  Chip,
  LinearProgress,
  Paper,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Typography,
} from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import { dashboardApi } from '../../api/dashboard';
import { formatDate, formatDuration, formatPercent } from '../../lib/format';
import { useSubscription } from '../../realtime/RealtimeProvider';
import { tokens } from '../../theme/theme';
import { ErrorState, Loading } from '../QueryState';

/** "Apprenants" tab of the course editor: each learner's progress, refreshed live. */
export function CourseLearnersTab({ courseId }: { courseId: number }) {
  const learners = useQuery({ queryKey: ['course-learners', courseId], queryFn: () => dashboardApi.courseLearners(courseId) });
  useSubscription(`/topic/courses/${courseId}/activity`, () => void learners.refetch());

  if (learners.isLoading) return <Loading />;
  if (learners.isError) return <ErrorState error={learners.error} onRetry={() => learners.refetch()} />;
  if (!learners.data) return null;

  if (learners.data.length === 0) {
    return (
      <Paper variant="outlined" sx={{ p: 3 }}>
        <Typography variant="h4" component="p" sx={{ mb: 1 }}>
          Aucun apprenant inscrit
        </Typography>
        <Typography color="text.secondary">
          Une fois le cours publié, chaque inscription apparaîtra ici avec la progression de l'apprenant.
        </Typography>
      </Paper>
    );
  }

  return (
    <TableContainer component={Paper} variant="outlined" tabIndex={0} role="region" aria-label="Apprenants du cours, défilement horizontal">
      <Table size="small" aria-label="Apprenants du cours">
        <TableHead>
          <TableRow>
            <TableCell>Apprenant</TableCell>
            <TableCell sx={{ minWidth: 160 }}>Progression</TableCell>
            <TableCell align="right">Leçons</TableCell>
            <TableCell align="right">Quiz réussis</TableCell>
            <TableCell align="right">Score moyen</TableCell>
            <TableCell align="right">Temps passé</TableCell>
            <TableCell>Dernière visite</TableCell>
          </TableRow>
        </TableHead>
        <TableBody>
          {learners.data.map((l) => (
            <TableRow key={l.learnerId} data-testid="learner-row">
              <TableCell>
                <Typography variant="body2" sx={{ fontWeight: 600 }}>
                  {l.name}
                </Typography>
                <Typography variant="body2" color="text.secondary">
                  {l.email}
                </Typography>
              </TableCell>
              <TableCell>
                <Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
                  <LinearProgress
                    variant="determinate"
                    value={l.progressPercent}
                    aria-label={`Progression de ${l.name}`}
                    sx={{ flex: 1, bgcolor: 'action.hover', '& .MuiLinearProgress-bar': { bgcolor: tokens.saffron } }}
                  />
                  <Typography variant="body2" sx={{ whiteSpace: 'nowrap', fontWeight: 600 }}>
                    {formatPercent(l.progressPercent)}
                  </Typography>
                </Box>
                {l.status === 'COMPLETED' && (
                  <Chip size="small" label={l.certificateCode ? `Certifié ${l.certificateCode}` : 'Terminé'} sx={{ mt: 0.5 }} />
                )}
              </TableCell>
              <TableCell align="right">
                {l.completedLessons} / {l.totalLessons}
              </TableCell>
              <TableCell align="right">
                {l.passedQuizzes} / {l.totalQuizzes}
              </TableCell>
              <TableCell align="right">{l.averageQuizScore === null ? '–' : formatPercent(l.averageQuizScore)}</TableCell>
              <TableCell align="right">{formatDuration(l.timeSpentSeconds) || '–'}</TableCell>
              <TableCell>{l.lastAccessedAt ? formatDate(l.lastAccessedAt) : '–'}</TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
    </TableContainer>
  );
}

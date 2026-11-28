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
import { useEffect, useRef } from 'react';
import { Link as RouterLink } from 'react-router-dom';
import { dashboardApi } from '../../api/dashboard';
import { formatDate, formatPercent, formatPrice } from '../../lib/format';
import { usePaymentConfig } from '../../lib/usePaymentConfig';
import { useSubscription } from '../../realtime/RealtimeProvider';
import type { TrainerDashboard as TrainerDashboardData } from '../../types/dashboard';
import { StatusChip } from '../course/CourseChips';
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

/** Trainer home: how the courses are doing, who needs a nudge, what just happened. */
export function TrainerDashboard({ firstName }: { firstName: string }) {
  const dashboard = useQuery({ queryKey: ['trainer-dashboard'], queryFn: dashboardApi.trainer });

  return (
    <Box sx={{ maxWidth: 1150 }}>
      <Typography variant="h2" component="h1" data-testid="dashboard-title" sx={{ mb: 1 }}>
        Bonjour {firstName}
      </Typography>
      <Typography color="text.secondary" sx={{ mb: 3 }}>
        Vos cours et vos apprenants, mis à jour en direct.
      </Typography>
      {dashboard.isLoading && <Loading />}
      {dashboard.isError && <ErrorState error={dashboard.error} onRetry={() => dashboard.refetch()} />}
      {dashboard.data && <TrainerDashboardContent data={dashboard.data} />}
    </Box>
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
  const config = usePaymentConfig();

  if (t.courses === 0) {
    return (
      <Paper variant="outlined" sx={{ p: 3 }}>
        <Typography variant="h4" component="p" sx={{ mb: 1 }}>
          Créez votre premier cours
        </Typography>
        <Typography color="text.secondary" sx={{ mb: 2 }}>
          Les statistiques de vos cours et de vos apprenants s'afficheront ici.
        </Typography>
        <Button variant="contained" component={RouterLink} to="/studio">
          Mes formations
        </Button>
      </Paper>
    );
  }

  return (
    <>
      {data.courses.map((c) => (
        <CourseActivityListener key={c.id} courseId={c.id} onActivity={refresh} />
      ))}

      {!courseTablesOnly && (
        <StatGrid columns={3}>
          <StatTile label="Cours publiés" value={`${t.publishedCourses} / ${t.courses}`} />
          <StatTile label="Apprenants" value={t.learners} detail={`${t.enrollments} inscription${t.enrollments > 1 ? 's' : ''}`} />
          <StatTile label="Progression moyenne" value={pct(t.averageProgress)} />
          <StatTile label="Cours terminés" value={t.completions} />
          <StatTile label="Quiz réussis" value={pct(t.quizPassRate)} detail="des tentatives" />
          <StatTile label="Ventes" value={formatPrice(t.revenueCents, config.data?.currency)} detail={`${t.sales} cours vendu${t.sales > 1 ? 's' : ''}`} />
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
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </TableContainer>

      <Typography variant="h4" component="h2" sx={{ mt: 4, mb: 0.5 }}>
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

import { Box, Button, Paper, Stack, Typography } from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import { Link as RouterLink } from 'react-router-dom';
import { adminApi, dashboardApi } from '../../api/dashboard';
import { formatPrice } from '../../lib/format';
import { usePaymentConfig } from '../../lib/usePaymentConfig';
import { ErrorState, Loading } from '../QueryState';
import { StatGrid, StatTile } from './StatTile';
import { TrainerDashboardContent } from './TrainerDashboard';
import { WeeklyBarChart } from './WeeklyBarChart';

/** Admin home: platform figures, growth, then every course as a trainer would see it. */
export function AdminDashboard({ firstName }: { firstName: string }) {
  const stats = useQuery({ queryKey: ['admin-stats'], queryFn: adminApi.stats, refetchInterval: 60_000 });
  const courses = useQuery({ queryKey: ['trainer-dashboard'], queryFn: dashboardApi.trainer });
  const config = usePaymentConfig();

  return (
    <Box sx={{ maxWidth: 1150 }}>
      <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2} sx={{ mb: 3, justifyContent: 'space-between', alignItems: { sm: 'flex-end' } }}>
        <Box>
          <Typography variant="h2" component="h1" data-testid="dashboard-title" sx={{ mb: 1 }}>
            Bonjour {firstName}
          </Typography>
          <Typography color="text.secondary">L'activité de toute la plateforme.</Typography>
        </Box>
        <Button variant="outlined" component={RouterLink} to="/admin">
          Gérer les comptes et catégories
        </Button>
      </Stack>

      {stats.isLoading && <Loading />}
      {stats.isError && <ErrorState error={stats.error} onRetry={() => stats.refetch()} />}
      {stats.data && (
        <>
          <StatGrid columns={3}>
            <StatTile
              label="Utilisateurs"
              value={stats.data.learners + stats.data.trainers + stats.data.admins}
              detail={`${stats.data.learners} apprenants, ${stats.data.trainers} formateurs`}
            />
            <StatTile label="Cours publiés" value={stats.data.publishedCourses} detail={`${stats.data.draftCourses} en brouillon`} />
            <StatTile label="Inscriptions" value={stats.data.enrollments} detail={`${stats.data.completions} cours terminés`} />
            <StatTile label="Certificats délivrés" value={stats.data.certificates} detail={`${stats.data.quizAttempts} tentatives de quiz`} />
            <StatTile label="Chiffre d'affaires" value={formatPrice(stats.data.revenueCents, config.data?.currency)} detail="cours et Premium, paiements confirmés" />
            <StatTile label="Abonnés Premium" value={stats.data.premiumSubscribers} detail="abonnements en cours" />
          </StatGrid>
          <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1fr 1fr' }, gap: 3, mt: 3 }}>
            <Paper variant="outlined" sx={{ p: { xs: 2, sm: 2.5 } }}>
              <WeeklyBarChart title="Nouveaux comptes par semaine" unit="comptes" data={stats.data.signupsPerWeek} />
            </Paper>
            <Paper variant="outlined" sx={{ p: { xs: 2, sm: 2.5 } }}>
              <WeeklyBarChart title="Inscriptions aux cours par semaine" unit="inscriptions" data={stats.data.enrollmentsPerWeek} />
            </Paper>
          </Box>
        </>
      )}

      {courses.data && (
        <Box sx={{ mt: 1 }}>
          <TrainerDashboardContent data={courses.data} courseTablesOnly />
        </Box>
      )}
    </Box>
  );
}

import ChevronRight from '@mui/icons-material/ChevronRight';
import GroupsOutlined from '@mui/icons-material/GroupsOutlined';
import HowToRegOutlined from '@mui/icons-material/HowToRegOutlined';
import LibraryBooksOutlined from '@mui/icons-material/LibraryBooksOutlined';
import QuestionAnswerOutlined from '@mui/icons-material/QuestionAnswerOutlined';
import ReviewsOutlined from '@mui/icons-material/ReviewsOutlined';
import WorkspacePremiumOutlined from '@mui/icons-material/WorkspacePremiumOutlined';
import { Box, Button, Paper, Rating, Stack, Typography, useTheme } from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import type { ReactNode } from 'react';
import { Link as RouterLink } from 'react-router-dom';
import { adminApi, dashboardApi } from '../../api/dashboard';
import { moderationApi } from '../../api/extras';
import { qaApi } from '../../api/qa';
import { formatPrice, formatRelative, plural } from '../../lib/format';
import { usePaymentConfig } from '../../lib/usePaymentConfig';
import { tokens } from '../../theme/theme';
import { ErrorState, Loading } from '../QueryState';
import { StatGrid, StatTile } from './StatTile';
import { TrainerDashboardContent } from './TrainerDashboard';
import { WeeklyBarChart } from './WeeklyBarChart';

const whole = new Intl.NumberFormat('fr-FR');

/** Admin home: headline figures, what needs attention, growth, then every course as a trainer would see it. */
export function AdminDashboard({ firstName }: { firstName: string }) {
  const theme = useTheme();
  const stats = useQuery({ queryKey: ['admin-stats'], queryFn: adminApi.stats, refetchInterval: 60_000 });
  const courses = useQuery({ queryKey: ['trainer-dashboard'], queryFn: dashboardApi.trainer });
  const config = usePaymentConfig();

  return (
    <Box sx={{ maxWidth: 1150 }}>
      {stats.isLoading && <Loading />}
      {stats.isError && <ErrorState error={stats.error} onRetry={() => stats.refetch()} />}
      {stats.data && (
        <>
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
            <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2} sx={{ justifyContent: 'space-between', alignItems: { sm: 'flex-start' }, position: 'relative' }}>
              <Box>
                <Typography sx={{ color: tokens.saffron, fontWeight: 700, letterSpacing: '0.08em', textTransform: 'uppercase', fontSize: '0.8rem' }}>
                  Administration
                </Typography>
                <Typography variant="h2" component="h1" data-testid="dashboard-title" sx={{ color: 'inherit', mb: 0.5 }}>
                  Bonjour {firstName}
                </Typography>
                <Typography sx={{ color: 'rgba(244,247,246,0.75)' }}>L'activité de toute la plateforme, mise à jour chaque minute.</Typography>
              </Box>
              <Button variant="contained" color="secondary" component={RouterLink} to="/admin" sx={{ flexShrink: 0 }}>
                Comptes, catégories et avis
              </Button>
            </Stack>
            <Box
              component="dl"
              sx={{ m: 0, mt: 3.5, display: 'grid', gridTemplateColumns: { xs: '1fr', sm: 'repeat(3, auto)' }, justifyContent: 'start', columnGap: 7, rowGap: 2, position: 'relative' }}
            >
              <Headline label="Chiffre d'affaires" value={formatPrice(stats.data.revenueCents, config.data?.currency)} />
              <Headline label="Utilisateurs" value={whole.format(stats.data.learners + stats.data.trainers + stats.data.admins)} />
              <Headline label="Abonnés Premium" value={whole.format(stats.data.premiumSubscribers)} />
            </Box>
          </Paper>

          <StatGrid columns={4}>
            <StatTile
              icon={<GroupsOutlined />}
              label="Apprenants"
              value={whole.format(stats.data.learners)}
              detail={`${plural(stats.data.trainers, 'formateur')}, ${plural(stats.data.disabledUsers, 'compte désactivé', 'comptes désactivés')}`}
            />
            <StatTile icon={<LibraryBooksOutlined />} label="Cours publiés" value={stats.data.publishedCourses} detail={`${stats.data.draftCourses} en brouillon`} />
            <StatTile icon={<HowToRegOutlined />} label="Inscriptions" value={whole.format(stats.data.enrollments)} detail={`${stats.data.completions} cours terminés`} />
            <StatTile
              icon={<WorkspacePremiumOutlined />}
              label="Certificats"
              value={whole.format(stats.data.certificates)}
              detail={`${whole.format(stats.data.quizAttempts)} tentatives de quiz`}
            />
          </StatGrid>

          <AttentionPanel />

          <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1fr 1fr' }, gap: 3, mt: 3 }}>
            <Paper variant="outlined" sx={{ p: { xs: 2, sm: 2.5 } }}>
              <WeeklyBarChart title="Nouveaux comptes par semaine" unit="comptes" data={stats.data.signupsPerWeek} />
            </Paper>
            <Paper variant="outlined" sx={{ p: { xs: 2, sm: 2.5 } }}>
              <WeeklyBarChart
                title="Inscriptions aux cours par semaine"
                unit="inscriptions"
                data={stats.data.enrollmentsPerWeek}
                color={theme.palette.mode === 'dark' ? '#8FD3B6' : tokens.ink}
              />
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

/** Things waiting for someone: unanswered learner questions, the latest reviews to check. */
function AttentionPanel() {
  const questions = useQuery({ queryKey: ['questions-inbox', false], queryFn: () => qaApi.inbox(true) });
  const reviews = useQuery({ queryKey: ['admin-reviews', '', 1], queryFn: () => moderationApi.reviews('', 0) });
  return (
    <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1fr 1fr' }, gap: 3, mt: 3 }}>
      <AttentionCard
        icon={<QuestionAnswerOutlined />}
        title="Questions sans réponse"
        count={questions.data?.length}
        empty="Toutes les questions des apprenants ont une réponse."
        link="/studio/questions"
        linkLabel="Ouvrir les questions"
      >
        {questions.data?.slice(0, 3).map((q) => (
          <Box component="li" key={q.questionId} sx={{ py: 1, '&:not(:last-of-type)': { borderBottom: 1, borderColor: 'divider' } }}>
            <Typography sx={{ fontWeight: 600, overflowWrap: 'anywhere' }} noWrap>
              {q.title}
            </Typography>
            <Typography variant="body2" color="text.secondary" noWrap>
              {q.courseTitle} · {q.authorName}, {formatRelative(q.createdAt)}
            </Typography>
          </Box>
        ))}
      </AttentionCard>
      <AttentionCard
        icon={<ReviewsOutlined />}
        title="Derniers avis"
        count={reviews.data?.totalElements}
        empty="Aucun avis pour le moment."
        link="/admin?tab=reviews"
        linkLabel="Modérer les avis"
      >
        {reviews.data?.content.slice(0, 3).map((r) => (
          <Box component="li" key={r.id} sx={{ py: 1, '&:not(:last-of-type)': { borderBottom: 1, borderColor: 'divider' } }}>
            <Stack direction="row" spacing={1} sx={{ alignItems: 'center', minWidth: 0 }}>
              <Rating value={r.rating} readOnly size="small" sx={{ '& .MuiRating-iconFilled': { color: tokens.saffron } }} aria-label={`${r.rating} sur 5`} />
              <Typography variant="body2" color="text.secondary" noWrap>
                {r.courseTitle}
              </Typography>
            </Stack>
            <Typography noWrap color={r.comment ? 'text.primary' : 'text.secondary'}>
              {r.comment ?? 'Note sans commentaire'}
            </Typography>
          </Box>
        ))}
      </AttentionCard>
    </Box>
  );
}

function AttentionCard({
  icon,
  title,
  count,
  empty,
  link,
  linkLabel,
  children,
}: {
  icon: ReactNode;
  title: string;
  count: number | undefined;
  empty: string;
  link: string;
  linkLabel: string;
  children: ReactNode;
}) {
  return (
    <Paper variant="outlined" component="section" aria-label={title} sx={{ p: { xs: 2, sm: 2.5 }, display: 'flex', flexDirection: 'column', minWidth: 0 }}>
      <Stack direction="row" spacing={1.25} sx={{ alignItems: 'center', mb: 1 }}>
        <Box aria-hidden sx={{ color: 'primary.main', display: 'inline-flex' }}>
          {icon}
        </Box>
        <Typography variant="h5" component="h2" sx={{ flex: 1 }}>
          {title}
        </Typography>
        {count !== undefined && count > 0 && (
          <Box
            sx={{ minWidth: 28, height: 28, px: 1, borderRadius: 14, display: 'grid', placeItems: 'center', bgcolor: tokens.saffron, color: '#1f1a00', fontWeight: 700, fontSize: '0.85rem' }}
          >
            {count}
          </Box>
        )}
      </Stack>
      {count === 0 ? (
        <Typography color="text.secondary" sx={{ flex: 1, py: 1 }}>
          {empty}
        </Typography>
      ) : (
        <Box component="ul" sx={{ listStyle: 'none', p: 0, m: 0, flex: 1, minWidth: 0 }}>
          {children}
        </Box>
      )}
      <Button component={RouterLink} to={link} endIcon={<ChevronRight />} sx={{ alignSelf: 'flex-start', mt: 1, ml: -1 }}>
        {linkLabel}
      </Button>
    </Paper>
  );
}

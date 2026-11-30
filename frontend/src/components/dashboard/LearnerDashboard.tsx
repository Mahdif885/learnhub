import { useTranslation } from 'react-i18next';
import { Box, Button, LinearProgress, Link, Paper, Stack, Typography } from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import { Link as RouterLink } from 'react-router-dom';
import { dashboardApi } from '../../api/dashboard';
import { formatDateTime, formatDuration, formatPercent } from '../../lib/format';
import { tokens } from '../../theme/theme';
import type { Enrollment } from '../../types/course';
import { CourseCover } from '../course/CourseCover';
import { ErrorState, Loading } from '../QueryState';
import { UpcomingLiveClasses } from '../liveclass/UpcomingLiveClasses';
import { NotificationFeed } from './NotificationFeed';
import { StatGrid, StatTile } from './StatTile';

function ProgressBar({ value, label }: { value: number; label: string }) {
  return (
    <LinearProgress
      variant="determinate"
      value={value}
      aria-label={label}
      sx={{ bgcolor: 'action.hover', '& .MuiLinearProgress-bar': { bgcolor: tokens.saffron } }}
    />
  );
}

const resumePath = (e: Enrollment) =>
  e.resumeLessonId ? `/learn/${e.course.slug}/${e.resumeLessonId}` : `/catalog/${e.course.slug}`;

/** Learner home: where to pick up, how far they are, what happened lately. */
export function LearnerDashboard({ firstName }: { firstName: string }) {
  const { t } = useTranslation();
  const dashboard = useQuery({ queryKey: ['learner-dashboard'], queryFn: dashboardApi.learner });

  return (
    <Box sx={{ maxWidth: 1150 }}>
      <Typography variant="h2" component="h1" data-testid="dashboard-title" sx={{ mb: 3 }}>
        {t('Bonjour {{name}}', { name: firstName })}
      </Typography>

      {dashboard.isLoading && <Loading />}
      {dashboard.isError && <ErrorState error={dashboard.error} onRetry={() => dashboard.refetch()} />}

      {dashboard.data && (
        <>
          {dashboard.data.resume ? (
            <Paper
              variant="outlined"
              data-testid="resume-card"
              sx={{ overflow: 'hidden', mb: 3, display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '220px 1fr' } }}
            >
              <CourseCover
                id={dashboard.data.resume.course.id}
                title={dashboard.data.resume.course.title}
                thumbnailUrl={dashboard.data.resume.course.thumbnailUrl}
                category={dashboard.data.resume.course.category?.slug}
                height={{ xs: 120, sm: '100%' }}
              />
              <Box sx={{ p: { xs: 2, sm: 3 } }}>
                <Typography color="text.secondary">{t("Reprendre là où vous vous êtes arrêté")}</Typography>
                <Typography variant="h3" component="h2" sx={{ mb: 2 }}>
                  {dashboard.data.resume.course.title}
                </Typography>
                <Stack direction="row" sx={{ justifyContent: 'space-between', mb: 0.5, maxWidth: 420 }}>
                  <Typography variant="body2">{t("Progression")}</Typography>
                  <Typography variant="body2" sx={{ fontWeight: 600 }}>
                    {formatPercent(dashboard.data.resume.progressPercent)}
                  </Typography>
                </Stack>
                <Box sx={{ maxWidth: 420, mb: 2.5 }}>
                  <ProgressBar value={dashboard.data.resume.progressPercent} label={t("Progression du cours")} />
                </Box>
                <Button variant="contained" size="large" component={RouterLink} to={resumePath(dashboard.data.resume)}>
                  {t("Reprendre le cours")}
                </Button>
              </Box>
            </Paper>
          ) : (
            <Paper variant="outlined" sx={{ p: 3, mb: 3 }}>
              <Typography variant="h4" component="h2" sx={{ mb: 1 }}>
                {dashboard.data.stats.completedCourses > 0 ? t('Tous vos cours sont terminés') : t('Commencez votre premier cours')}
              </Typography>
              <Typography color="text.secondary" sx={{ mb: 2 }}>
                {t("Parcourez le catalogue pour trouver une nouvelle formation.")}
              </Typography>
              <Button variant="contained" component={RouterLink} to="/catalog">
                {t("Parcourir le catalogue")}
              </Button>
            </Paper>
          )}

          <UpcomingLiveClasses />

          <StatGrid columns={5}>
            <StatTile label={t("Cours en cours")} value={dashboard.data.stats.activeCourses} />
            <StatTile label={t("Cours terminés")} value={dashboard.data.stats.completedCourses} />
            <StatTile label={t("Leçons terminées")} value={dashboard.data.stats.lessonsCompleted} />
            <StatTile label={t("Temps d'apprentissage")} value={formatDuration(dashboard.data.stats.timeSpentSeconds) || '0 min'} />
            <StatTile
              label={t("Score moyen aux quiz")}
              value={dashboard.data.stats.averageQuizScore === null ? '–' : formatPercent(dashboard.data.stats.averageQuizScore)}
            />
          </StatGrid>

          <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', lg: '3fr 2fr' }, gap: 3, mt: 3, alignItems: 'start' }}>
            <Stack spacing={3}>
              {dashboard.data.inProgress.length > 1 && (
                <Paper variant="outlined" sx={{ p: { xs: 2, sm: 2.5 } }}>
                  <Typography variant="h5" component="h2" sx={{ mb: 2 }}>
                    {t("Vos cours en cours")}
                  </Typography>
                  <Stack component="ul" spacing={2} sx={{ listStyle: 'none', m: 0, p: 0 }}>
                    {dashboard.data.inProgress.map((e) => (
                      <Box component="li" key={e.id}>
                        <Stack direction="row" spacing={2} sx={{ justifyContent: 'space-between', mb: 0.5 }}>
                          <Link component={RouterLink} to={resumePath(e)} sx={{ fontWeight: 600 }}>
                            {e.course.title}
                          </Link>
                          <Typography variant="body2" sx={{ fontWeight: 600, whiteSpace: 'nowrap' }}>
                            {formatPercent(e.progressPercent)}
                          </Typography>
                        </Stack>
                        <ProgressBar value={e.progressPercent} label={t('Progression : {{title}}', { title: e.course.title })} />
                      </Box>
                    ))}
                  </Stack>
                </Paper>
              )}

              <Paper variant="outlined" sx={{ p: { xs: 2, sm: 2.5 } }}>
                <Typography variant="h5" component="h2" sx={{ mb: 2 }}>
                  {t("Derniers quiz")}
                </Typography>
                {dashboard.data.recentAttempts.length === 0 ? (
                  <Typography color="text.secondary">{t("Vos résultats de quiz apparaîtront ici.")}</Typography>
                ) : (
                  <Stack component="ul" spacing={1.5} sx={{ listStyle: 'none', m: 0, p: 0 }}>
                    {dashboard.data.recentAttempts.map((a, i) => (
                      <Stack component="li" key={`${a.quizId}-${i}`} direction="row" spacing={2} sx={{ justifyContent: 'space-between' }}>
                        <Box sx={{ minWidth: 0 }}>
                          <Link component={RouterLink} to={`/learn/${a.courseSlug}/quiz/${a.quizId}`} sx={{ fontWeight: 600 }}>
                            {a.quizTitle}
                          </Link>
                          <Typography variant="body2" color="text.secondary">
                            {a.courseTitle}, {formatDateTime(a.submittedAt)}
                          </Typography>
                        </Box>
                        <Box sx={{ textAlign: 'right', flexShrink: 0 }}>
                          <Typography sx={{ fontWeight: 600 }}>{formatPercent(a.percentage)}</Typography>
                          <Typography variant="body2" color={a.passed ? 'success.main' : 'text.secondary'}>
                            {a.passed ? t('Réussi') : t('Non réussi')}
                          </Typography>
                        </Box>
                      </Stack>
                    ))}
                  </Stack>
                )}
              </Paper>
            </Stack>

            <Stack spacing={3}>
              <NotificationFeed />
              <Paper variant="outlined" sx={{ p: { xs: 2, sm: 2.5 } }}>
                <Typography variant="h5" component="h2" sx={{ mb: 1.5 }}>
                  {t("Certificats")}
                </Typography>
                {dashboard.data.certificates.length === 0 ? (
                  <Typography color="text.secondary">{t("Terminez un cours à 100 % pour obtenir votre premier certificat.")}</Typography>
                ) : (
                  <Stack component="ul" spacing={1} sx={{ listStyle: 'none', m: 0, p: 0, mb: 1.5 }}>
                    {dashboard.data.certificates.map((c) => (
                      <Box component="li" key={c.code} sx={{ borderLeft: 3, borderColor: tokens.saffron, pl: 1.5 }}>
                        <Typography sx={{ fontWeight: 600 }}>{c.courseTitle}</Typography>
                        <Typography variant="body2" color="text.secondary">
                          {c.code}
                        </Typography>
                      </Box>
                    ))}
                  </Stack>
                )}
                {dashboard.data.stats.certificates > 0 && (
                  <Button component={RouterLink} to="/certificates">
                    {t("Voir mes certificats")}
                  </Button>
                )}
              </Paper>
            </Stack>
          </Box>
        </>
      )}
    </Box>
  );
}

import { useTranslation } from 'react-i18next';
import { Box, Button, Chip, LinearProgress, Paper, Stack, Typography } from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import { Link as RouterLink } from 'react-router-dom';
import { certificateApi } from '../api/certificates';
import { catalogApi } from '../api/courses';
import { DownloadCertificateButton } from '../components/certificate/DownloadCertificateButton';
import { CourseCover } from '../components/course/CourseCover';
import { ErrorState, Loading } from '../components/QueryState';
import { formatDate } from '../lib/format';
import { tokens } from '../theme/theme';

/** Courses the learner is enrolled in, most recently opened first. */
export function MyCoursesPage() {
  const { t } = useTranslation();
  const enrollments = useQuery({ queryKey: ['enrollments'], queryFn: catalogApi.myEnrollments });
  const hasCompleted = enrollments.data?.some((e) => e.status === 'COMPLETED') ?? false;
  const certificates = useQuery({ queryKey: ['certificates'], queryFn: certificateApi.mine, enabled: hasCompleted });
  const certificateFor = (courseId: number) => certificates.data?.find((c) => c.courseId === courseId);

  return (
    <Box sx={{ maxWidth: 960 }}>
      <Typography variant="h2" component="h1" sx={{ mb: 1 }}>
        {t("Mes cours")}
      </Typography>
      <Typography color="text.secondary" sx={{ mb: 4 }}>
        {t("Reprenez vos formations là où vous les avez laissées.")}
      </Typography>

      {enrollments.isLoading && <Loading />}
      {enrollments.isError && <ErrorState error={enrollments.error} onRetry={() => enrollments.refetch()} />}

      {enrollments.data?.length === 0 && (
        <Stack spacing={2} sx={{ alignItems: 'flex-start' }}>
          <Typography variant="h4" component="p">
            {t("Vous n'êtes inscrit à aucun cours.")}
          </Typography>
          <Button variant="contained" component={RouterLink} to="/catalog">
            {t("Parcourir le catalogue")}
          </Button>
        </Stack>
      )}

      <Stack spacing={2} component="ul" sx={{ listStyle: 'none', m: 0, p: 0 }}>
        {enrollments.data?.map((enrollment) => {
          const { course } = enrollment;
          const percent = Math.round(enrollment.progressPercent);
          return (
            <Paper component="li" variant="outlined" key={enrollment.id} data-testid="enrollment" sx={{ overflow: 'hidden' }}>
              <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '200px 1fr' } }}>
                <CourseCover id={course.id} title={course.title} thumbnailUrl={course.thumbnailUrl} category={course.category?.slug} height={{ xs: 120, sm: '100%' }} />
                <Box sx={{ p: 2.5, display: 'flex', flexDirection: 'column', gap: 1.5 }}>
                  <Box>
                    <Stack direction="row" spacing={1} sx={{ alignItems: 'center', flexWrap: 'wrap' }}>
                      <Typography variant="h4" component="h2">
                        {course.title}
                      </Typography>
                      {enrollment.status === 'COMPLETED' && (
                        <Chip size="small" label={t("Terminé")} sx={{ bgcolor: tokens.saffron, color: tokens.ink, fontWeight: 600 }} />
                      )}
                    </Stack>
                    <Typography variant="body2" color="text.secondary">
                      {course.trainer.firstName} {course.trainer.lastName}, inscrit le {formatDate(enrollment.enrolledAt)}
                    </Typography>
                  </Box>
                  <Box>
                    <Stack direction="row" sx={{ justifyContent: 'space-between', mb: 0.5 }}>
                      <Typography variant="body2">{t("Progression")}</Typography>
                      <Typography variant="body2" sx={{ fontWeight: 600 }}>
                        {percent} %
                      </Typography>
                    </Stack>
                    <LinearProgress
                      variant="determinate"
                      value={percent}
                      aria-label={`Progression : ${percent} %`}
                      sx={{ bgcolor: 'action.hover', '& .MuiLinearProgress-bar': { bgcolor: tokens.saffron } }}
                    />
                  </Box>
                  <Box>
                    <Button
                      variant="contained"
                      component={RouterLink}
                      to={enrollment.resumeLessonId ? `/learn/${course.slug}/${enrollment.resumeLessonId}` : `/catalog/${course.slug}`}
                      data-testid="continue-course"
                    >
                      {enrollment.status === 'COMPLETED' ? t('Revoir le cours') : percent > 0 ? t('Continuer') : t('Commencer')}
                    </Button>
                    <Button component={RouterLink} to={`/catalog/${course.slug}`} sx={{ ml: 1 }}>
                      {t("Programme")}
                    </Button>
                    {certificateFor(course.id) && (
                      <DownloadCertificateButton certificate={certificateFor(course.id)!} label={t("Certificat")} sx={{ ml: 1 }} />
                    )}
                  </Box>
                </Box>
              </Box>
            </Paper>
          );
        })}
      </Stack>
    </Box>
  );
}

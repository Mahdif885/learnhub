import ArrowBack from '@mui/icons-material/ArrowBack';
import { Alert, Box, Button, LinearProgress, Link, Paper, Stack, Typography } from '@mui/material';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState, type ReactNode } from 'react';
import { Link as RouterLink, useNavigate, useParams } from 'react-router-dom';
import { parseApiError } from '../api/client';
import { certificateApi } from '../api/certificates';
import { catalogApi } from '../api/courses';
import { DownloadCertificateButton } from '../components/certificate/DownloadCertificateButton';
import { useAuth } from '../auth/AuthContext';
import { LevelChip, StatusChip } from '../components/course/CourseChips';
import { CourseCover } from '../components/course/CourseCover';
import { CourseOutline } from '../components/course/CourseOutline';
import { ErrorState, Loading } from '../components/QueryState';
import { canOpenLesson, orderedLessons } from '../lib/course';
import { courseDuration, formatDate, formatPercent, LANGUAGE_LABELS, plural } from '../lib/format';
import { tokens } from '../theme/theme';

export function CourseDetailPage() {
  const { slug = '' } = useParams();
  const { user } = useAuth();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [enrollError, setEnrollError] = useState<string | null>(null);

  const course = useQuery({ queryKey: ['course', slug], queryFn: () => catalogApi.bySlug(slug) });
  const completed = course.data?.progress?.status === 'COMPLETED';
  const certificates = useQuery({ queryKey: ['certificates'], queryFn: certificateApi.mine, enabled: completed });
  const certificate = certificates.data?.find((c) => c.courseId === course.data?.summary.id);

  const enroll = useMutation({
    mutationFn: (courseId: number) => catalogApi.enroll(courseId),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ['course', slug] });
      await queryClient.invalidateQueries({ queryKey: ['enrollments'] });
      const first = course.data && orderedLessons(course.data)[0];
      if (first) navigate(`/learn/${slug}/${first.id}`);
    },
    onError: (error) => setEnrollError(parseApiError(error).message),
  });

  if (course.isLoading) return <Loading />;
  if (course.isError) return <ErrorState error={course.error} onRetry={() => course.refetch()} />;
  if (!course.data) return null;

  const detail = course.data;
  const { summary } = detail;
  const firstLesson = orderedLessons(detail)[0];
  const duration = courseDuration(summary.totalDurationSeconds, summary.estimatedDurationMinutes);
  const isLearner = user?.role === 'APPRENANT';

  const facts = [
    { label: 'Niveau', value: <LevelChip level={summary.level} /> },
    { label: 'Contenu', value: `${plural(summary.moduleCount, 'module')}, ${plural(summary.lessonCount, 'leçon')}` },
    duration && { label: 'Durée', value: duration },
    { label: 'Langue', value: LANGUAGE_LABELS[summary.language] ?? summary.language },
    { label: 'Inscrits', value: String(summary.enrollmentCount) },
    summary.publishedAt && { label: 'Publié le', value: formatDate(summary.publishedAt) },
  ].filter(Boolean) as { label: string; value: ReactNode }[];

  let action: ReactNode = null;
  if (detail.canEdit) {
    action = (
      <Button variant="contained" component={RouterLink} to={`/studio/courses/${summary.id}`} data-testid="edit-course">
        Modifier le cours
      </Button>
    );
  } else if (detail.enrolled && firstLesson) {
    const progress = detail.progress;
    const resume = progress?.resumeLessonId ?? firstLesson.id;
    const started = (progress?.completedItems ?? 0) > 0;
    action = (
      <Box sx={{ maxWidth: 420 }}>
        {progress && (
          <Box sx={{ mb: 2 }}>
            <Stack direction="row" sx={{ justifyContent: 'space-between', mb: 0.5 }}>
              <Typography sx={{ fontWeight: 600 }}>
                {progress.status === 'COMPLETED' ? 'Cours terminé' : 'Votre progression'}
              </Typography>
              <Typography sx={{ fontWeight: 600 }} data-testid="course-progress">
                {formatPercent(progress.percent)}
              </Typography>
            </Stack>
            <LinearProgress
              variant="determinate"
              value={progress.percent}
              aria-label={`Progression : ${formatPercent(progress.percent)}`}
              sx={{ bgcolor: 'action.hover', '& .MuiLinearProgress-bar': { bgcolor: tokens.saffron } }}
            />
            <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>
              {progress.completedItems} sur {plural(progress.totalItems, 'étape')} : leçons terminées et quiz réussis
              {progress.completedAt && `, terminé le ${formatDate(progress.completedAt)}`}
            </Typography>
          </Box>
        )}
        <Stack direction="row" spacing={1.5} sx={{ flexWrap: 'wrap', rowGap: 1 }}>
          <Button
            variant={certificate ? 'outlined' : 'contained'}
            component={RouterLink}
            to={`/learn/${slug}/${resume}`}
            data-testid="start-course"
          >
            {progress?.status === 'COMPLETED' ? 'Revoir le cours' : started ? 'Continuer le cours' : 'Commencer le cours'}
          </Button>
          {certificate && <DownloadCertificateButton certificate={certificate} variant="contained" />}
        </Stack>
      </Box>
    );
  } else if (isLearner) {
    action = (
      <Button
        variant="contained"
        size="large"
        disabled={enroll.isPending}
        onClick={() => enroll.mutate(summary.id)}
        data-testid="enroll"
      >
        {enroll.isPending ? 'Inscription…' : "S'inscrire gratuitement"}
      </Button>
    );
  }

  return (
    <Box sx={{ maxWidth: 1100 }}>
      <Link component={RouterLink} to="/catalog" sx={{ display: 'inline-flex', alignItems: 'center', gap: 0.5, mb: 2 }}>
        <ArrowBack fontSize="small" /> Catalogue
      </Link>

      {summary.status !== 'PUBLISHED' && (
        <Alert severity="info" sx={{ mb: 2 }}>
          Ce cours est un brouillon : seuls vous et les administrateurs pouvez le voir.
        </Alert>
      )}

      <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '3fr 2fr' }, gap: { xs: 3, md: 5 }, mb: 5 }}>
        <Box>
          <Stack direction="row" spacing={1} sx={{ mb: 1.5, alignItems: 'center' }}>
            {summary.category && (
              <Typography color="primary" sx={{ fontWeight: 600 }}>
                {summary.category.name}
              </Typography>
            )}
            {detail.canEdit && <StatusChip status={summary.status} />}
          </Stack>
          <Typography variant="h1" data-testid="course-title" sx={{ mb: 2 }}>
            {summary.title}
          </Typography>
          {summary.shortDescription && (
            <Typography sx={{ fontSize: '1.15rem', mb: 2, maxWidth: 640 }}>{summary.shortDescription}</Typography>
          )}
          <Typography color="text.secondary" sx={{ mb: 3 }}>
            Par {summary.trainer.firstName} {summary.trainer.lastName}
          </Typography>
          {enrollError && (
            <Alert severity="error" sx={{ mb: 2 }}>
              {enrollError}
            </Alert>
          )}
          {action}
          {!user && (
            <Typography color="text.secondary">
              <Link component={RouterLink} to="/login">
                Connectez-vous
              </Link>{' '}
              pour vous inscrire.
            </Typography>
          )}
        </Box>
        <Paper variant="outlined" sx={{ overflow: 'hidden', alignSelf: 'start' }}>
          <CourseCover id={summary.id} title={summary.title} thumbnailUrl={summary.thumbnailUrl} category={summary.category?.slug} height={180} />
          <Box component="dl" sx={{ m: 0, p: 2.5, display: 'grid', gridTemplateColumns: 'auto 1fr', rowGap: 1.25, columnGap: 3 }}>
            {facts.map((fact) => (
              <Box key={fact.label} sx={{ display: 'contents' }}>
                <Typography component="dt" color="text.secondary">
                  {fact.label}
                </Typography>
                <Typography component="dd" sx={{ m: 0, fontWeight: 600 }}>
                  {fact.value}
                </Typography>
              </Box>
            ))}
          </Box>
        </Paper>
      </Box>

      <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '3fr 2fr' }, gap: { xs: 4, md: 5 } }}>
        <Box component="section" aria-labelledby="program-title">
          <Typography id="program-title" variant="h3" component="h2" sx={{ mb: 2.5 }}>
            Programme
          </Typography>
          <CourseOutline
            slug={slug}
            modules={detail.modules}
            completedLessonIds={detail.progress?.completedLessonIds}
            passedQuizIds={detail.progress?.passedQuizIds}
            canOpen={(lesson) => canOpenLesson(detail, lesson)}
          />
        </Box>
        {(detail.description || summary.trainer.bio) && (
          <Box component="section">
            {detail.description && (
              <>
                <Typography variant="h3" component="h2" sx={{ mb: 1.5 }}>
                  À propos de ce cours
                </Typography>
                <Typography sx={{ whiteSpace: 'pre-line', mb: 4 }}>{detail.description}</Typography>
              </>
            )}
            {summary.trainer.bio && (
              <>
                <Typography variant="h4" component="h2" sx={{ mb: 1 }}>
                  Votre formateur
                </Typography>
                <Typography sx={{ fontWeight: 600 }}>
                  {summary.trainer.firstName} {summary.trainer.lastName}
                </Typography>
                <Typography color="text.secondary">{summary.trainer.bio}</Typography>
              </>
            )}
          </Box>
        )}
      </Box>
    </Box>
  );
}

import ArrowBack from '@mui/icons-material/ArrowBack';
import CheckCircle from '@mui/icons-material/CheckCircle';
import ChevronLeft from '@mui/icons-material/ChevronLeft';
import ChevronRight from '@mui/icons-material/ChevronRight';
import DownloadOutlined from '@mui/icons-material/DownloadOutlined';
import ListAlt from '@mui/icons-material/ListAlt';
import RadioButtonUnchecked from '@mui/icons-material/RadioButtonUnchecked';
import { Alert, Box, Button, Drawer, LinearProgress, Link, Paper, Stack, Typography, useMediaQuery, useTheme } from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import axios from 'axios';
import { useState, type SyntheticEvent } from 'react';
import { Link as RouterLink, useParams } from 'react-router-dom';
import { mediaUrl } from '../api/client';
import { catalogApi } from '../api/courses';
import { CourseOutline } from '../components/course/CourseOutline';
import { ErrorState, Loading } from '../components/QueryState';
import { canOpenLesson, orderedLessons } from '../lib/course';
import { formatDuration, formatFileSize, formatPercent, LESSON_TYPE_LABELS } from '../lib/format';
import { useLessonTracking } from '../lib/useLessonTracking';
import { tokens } from '../theme/theme';
import type { CourseDetail, Lesson } from '../types/course';

/** Lesson player: outline on the side, the video, document or text in the main area. */
export function LessonPage() {
  const { slug = '', lessonId = '' } = useParams();
  const id = Number(lessonId);
  const theme = useTheme();
  const wide = useMediaQuery(theme.breakpoints.up('lg'));
  const [outlineOpen, setOutlineOpen] = useState(false);

  const course = useQuery({ queryKey: ['course', slug], queryFn: () => catalogApi.bySlug(slug) });
  const lesson = useQuery({
    queryKey: ['lesson', id],
    queryFn: () => catalogApi.lesson(id),
    enabled: Number.isFinite(id),
    retry: (count, error) => !(axios.isAxiosError(error) && [403, 404].includes(error.response?.status ?? 0)) && count < 1,
  });
  const tracking = useLessonTracking(lesson.data, slug);

  if (course.isLoading) return <Loading />;
  if (course.isError) return <ErrorState error={course.error} onRetry={() => course.refetch()} />;
  if (!course.data) return null;

  const detail = course.data;
  const lessons = orderedLessons(detail);
  const index = lessons.findIndex((l) => l.id === id);
  const previous = index > 0 ? lessons[index - 1] : undefined;
  const next = index >= 0 && index < lessons.length - 1 ? lessons[index + 1] : undefined;

  const outline = (
    <Box sx={{ p: wide ? 0 : 2.5, width: wide ? 'auto' : 320 }}>
      <Typography variant="h5" component="h2" sx={{ mb: detail.progress ? 1 : 2 }}>
        {detail.summary.title}
      </Typography>
      {detail.progress && (
        <Box sx={{ mb: 2.5 }}>
          <Typography variant="body2" color="text.secondary" sx={{ mb: 0.5 }} data-testid="course-progress">
            {formatPercent(detail.progress.percent)} terminé
          </Typography>
          <LinearProgress
            variant="determinate"
            value={detail.progress.percent}
            aria-label={`Progression du cours : ${formatPercent(detail.progress.percent)}`}
            sx={{ bgcolor: 'action.hover', '& .MuiLinearProgress-bar': { bgcolor: tokens.saffron } }}
          />
        </Box>
      )}
      <CourseOutline
        dense
        slug={slug}
        modules={detail.modules}
        currentLessonId={id}
        completedLessonIds={detail.progress?.completedLessonIds}
        passedQuizIds={detail.progress?.passedQuizIds}
        canOpen={(l) => canOpenLesson(detail, l)}
      />
    </Box>
  );

  return (
    <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', lg: '300px 1fr' }, gap: 4, maxWidth: 1400 }}>
      {wide ? (
        <Box component="aside" sx={{ position: 'sticky', top: 88, alignSelf: 'start', maxHeight: 'calc(100dvh - 110px)', overflowY: 'auto', pr: 1 }}>
          {outline}
        </Box>
      ) : (
        <Drawer open={outlineOpen} onClose={() => setOutlineOpen(false)}>
          {outline}
        </Drawer>
      )}

      <Box sx={{ minWidth: 0 }}>
        <Stack direction="row" spacing={2} sx={{ mb: 2, alignItems: 'center', justifyContent: 'space-between' }}>
          <Link component={RouterLink} to={`/catalog/${slug}`} sx={{ display: 'inline-flex', alignItems: 'center', gap: 0.5 }}>
            <ArrowBack fontSize="small" /> Page du cours
          </Link>
          {!wide && (
            <Button startIcon={<ListAlt />} onClick={() => setOutlineOpen(true)}>
              Programme
            </Button>
          )}
        </Stack>

        {lesson.isLoading && <Loading />}
        {lesson.isError && <LessonError error={lesson.error} detail={detail} />}
        {lesson.data && <LessonContent lesson={lesson.data} resumeAt={tracking.resumeAt} onVideoTime={tracking.onVideoTime} />}

        {lesson.data && tracking.tracked && (
          <Paper
            variant="outlined"
            sx={{
              mt: 4,
              p: 2,
              display: 'flex',
              alignItems: 'center',
              gap: 2,
              flexWrap: 'wrap',
              borderColor: tracking.completed ? tokens.saffron : 'divider',
            }}
          >
            {tracking.completed ? (
              <CheckCircle sx={{ color: tokens.saffron }} />
            ) : (
              <RadioButtonUnchecked sx={{ color: 'text.secondary' }} />
            )}
            <Typography sx={{ flex: 1, minWidth: 200 }}>
              {tracking.completed
                ? 'Leçon terminée.'
                : lesson.data.type === 'VIDEO'
                  ? 'La leçon sera marquée terminée quand vous aurez regardé presque toute la vidéo.'
                  : 'Marquez la leçon comme terminée une fois lue.'}
            </Typography>
            <Button
              variant={tracking.completed ? 'text' : 'contained'}
              disabled={tracking.saving}
              onClick={() => tracking.setCompleted(!tracking.completed)}
              data-testid="toggle-complete"
            >
              {tracking.completed ? 'Marquer comme non terminée' : 'Marquer comme terminée'}
            </Button>
          </Paper>
        )}

        <Stack direction="row" sx={{ mt: 4, justifyContent: 'space-between', gap: 2 }}>
          {previous && canOpenLesson(detail, previous) ? (
            <Button startIcon={<ChevronLeft />} component={RouterLink} to={`/learn/${slug}/${previous.id}`}>
              {previous.title}
            </Button>
          ) : (
            <span />
          )}
          {next && canOpenLesson(detail, next) && (
            <Button
              variant={!tracking.tracked || tracking.completed ? 'contained' : 'outlined'}
              endIcon={<ChevronRight />}
              component={RouterLink}
              to={`/learn/${slug}/${next.id}`}
              data-testid="next-lesson"
            >
              {next.title}
            </Button>
          )}
        </Stack>
      </Box>
    </Box>
  );
}

function LessonContent({
  lesson,
  resumeAt,
  onVideoTime,
}: {
  lesson: Lesson;
  resumeAt: number;
  onVideoTime: (current: number, duration: number) => void;
}) {
  // Resume where the learner stopped, unless that was the very beginning or the very end.
  const onLoaded = (event: SyntheticEvent<HTMLVideoElement>) => {
    const video = event.currentTarget;
    if (resumeAt > 5 && resumeAt < video.duration - 10) video.currentTime = resumeAt;
  };
  const duration = formatDuration(lesson.durationSeconds);
  return (
    <Box component="article">
      <Typography variant="body2" color="text.secondary" sx={{ mb: 0.5 }}>
        {LESSON_TYPE_LABELS[lesson.type]}
        {duration && `, ${duration}`}
      </Typography>
      <Typography variant="h2" component="h1" data-testid="lesson-title" sx={{ mb: 3 }}>
        {lesson.title}
      </Typography>

      {lesson.type === 'VIDEO' && lesson.media && (
        <Box
          component="video"
          key={lesson.media.id}
          controls
          preload="metadata"
          src={mediaUrl(lesson.media.contentUrl)}
          onLoadedMetadata={onLoaded}
          onTimeUpdate={(event: SyntheticEvent<HTMLVideoElement>) =>
            onVideoTime(event.currentTarget.currentTime, event.currentTarget.duration)
          }
          sx={{ width: '100%', maxHeight: '70vh', bgcolor: '#000', borderRadius: 2, display: 'block' }}
        >
          Votre navigateur ne peut pas lire cette vidéo.
        </Box>
      )}

      {lesson.type === 'DOCUMENT' && lesson.media && <DocumentViewer lesson={lesson} />}

      {lesson.content && (
        <Typography
          data-testid="lesson-content"
          sx={{ whiteSpace: 'pre-line', mt: lesson.type === 'TEXT' ? 0 : 3, maxWidth: '72ch', fontSize: '1.05rem', lineHeight: 1.7 }}
        >
          {lesson.content}
        </Typography>
      )}
    </Box>
  );
}

function DocumentViewer({ lesson }: { lesson: Lesson }) {
  const media = lesson.media!;
  const url = mediaUrl(media.contentUrl);
  const isPdf = media.contentType === 'application/pdf';
  return (
    <Paper variant="outlined" sx={{ overflow: 'hidden' }}>
      {isPdf && (
        <Box component="iframe" title={media.originalName} src={url} sx={{ display: 'block', width: '100%', height: '75vh', border: 0 }} />
      )}
      <Stack direction="row" spacing={2} sx={{ p: 2, alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap' }}>
        <Box sx={{ minWidth: 0 }}>
          <Typography sx={{ fontWeight: 600 }} noWrap>
            {media.originalName}
          </Typography>
          <Typography variant="body2" color="text.secondary">
            {formatFileSize(media.size)}
          </Typography>
        </Box>
        <Button variant="outlined" startIcon={<DownloadOutlined />} href={url} download={media.originalName}>
          Télécharger
        </Button>
      </Stack>
    </Paper>
  );
}

function LessonError({ error, detail }: { error: unknown; detail: CourseDetail }) {
  const status = axios.isAxiosError(error) ? error.response?.status : undefined;
  if (status === 403) {
    return (
      <Alert
        severity="info"
        action={
          <Button color="inherit" component={RouterLink} to={`/catalog/${detail.summary.slug}`}>
            Voir le cours
          </Button>
        }
      >
        Cette leçon est réservée aux inscrits. Inscrivez-vous au cours pour y accéder.
      </Alert>
    );
  }
  return <ErrorState error={error} />;
}

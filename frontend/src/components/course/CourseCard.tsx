import { Box, CardActionArea, Paper, Stack, Typography } from '@mui/material';
import { Link as RouterLink } from 'react-router-dom';
import { courseDuration, formatPrice, plural } from '../../lib/format';
import { usePaymentConfig } from '../../lib/usePaymentConfig';
import type { CourseSummary } from '../../types/course';
import { LevelChip } from './CourseChips';
import { CourseCover } from './CourseCover';
import { RatingSummary } from './RatingSummary';

/** Catalog tile: cover, title, trainer and the facts that help choose a course. */
export function CourseCard({ course }: { course: CourseSummary }) {
  const duration = courseDuration(course.totalDurationSeconds, course.estimatedDurationMinutes);
  const config = usePaymentConfig();
  return (
    <Paper variant="outlined" sx={{ overflow: 'hidden', height: '100%' }}>
      <CardActionArea
        component={RouterLink}
        to={`/catalog/${course.slug}`}
        data-testid="course-card"
        sx={{ height: '100%', display: 'flex', flexDirection: 'column', alignItems: 'stretch' }}
      >
        <CourseCover id={course.id} title={course.title} thumbnailUrl={course.thumbnailUrl} category={course.category?.slug} />
        <Box sx={{ p: 2, display: 'flex', flexDirection: 'column', gap: 1, flex: 1 }}>
          {course.category && (
            <Typography variant="body2" color="primary" sx={{ fontWeight: 600 }}>
              {course.category.name}
            </Typography>
          )}
          <Typography variant="h5" component="h2" sx={{ lineHeight: 1.25 }}>
            {course.title}
          </Typography>
          {course.shortDescription && (
            <Typography
              variant="body2"
              color="text.secondary"
              sx={{ display: '-webkit-box', WebkitLineClamp: 2, WebkitBoxOrient: 'vertical', overflow: 'hidden' }}
            >
              {course.shortDescription}
            </Typography>
          )}
          <Typography variant="body2" color="text.secondary">
            {course.trainer.firstName} {course.trainer.lastName}
          </Typography>
          {course.ratingCount > 0 && <RatingSummary average={course.ratingAverage} count={course.ratingCount} />}
          <Box sx={{ flex: 1 }} />
          <Stack direction="row" spacing={1.5} sx={{ alignItems: 'center', flexWrap: 'wrap' }}>
            <LevelChip level={course.level} />
            <Typography variant="body2" color="text.secondary">
              {plural(course.lessonCount, 'leçon')}
              {duration && `, ${duration}`}
            </Typography>
            <Typography
              sx={{ ml: 'auto !important', fontWeight: 700, color: course.priceCents ? 'text.primary' : 'primary.main' }}
              data-testid="course-price"
            >
              {course.priceCents ? formatPrice(course.priceCents, config.data?.currency) : 'Gratuit'}
            </Typography>
          </Stack>
        </Box>
      </CardActionArea>
    </Paper>
  );
}

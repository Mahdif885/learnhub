import { useTranslation } from 'react-i18next';
import ChevronLeft from '@mui/icons-material/ChevronLeft';
import ChevronRight from '@mui/icons-material/ChevronRight';
import { Box, Button, Stack, Typography } from '@mui/material';
import { Link as RouterLink } from 'react-router-dom';
import { canOpenLesson, itemPath, programItems, type ProgramItem } from '../../lib/course';
import type { CourseDetail } from '../../types/course';

/**
 * Previous / next step at the bottom of a lesson or a quiz, following the program order:
 * after the last lesson of a module comes its quiz, then the next module.
 */
export function ProgramNav({
  course,
  slug,
  current,
  emphasizeNext = true,
}: {
  course: CourseDetail;
  slug: string;
  current: Pick<ProgramItem, 'kind' | 'id'>;
  emphasizeNext?: boolean;
}) {
  const { t } = useTranslation();
  const items = programItems(course);
  const index = items.findIndex((i) => i.kind === current.kind && i.id === current.id);
  const previous = index > 0 ? items[index - 1] : undefined;
  const next = index >= 0 && index < items.length - 1 ? items[index + 1] : undefined;
  const open = (item?: ProgramItem) => item !== undefined && canOpenLesson(course, item);

  return (
    <Stack direction="row" sx={{ mt: 4, justifyContent: 'space-between', gap: 2, flexWrap: 'wrap' }}>
      {open(previous) ? (
        <Button startIcon={<ChevronLeft />} component={RouterLink} to={itemPath(slug, previous!)} sx={{ textAlign: 'left' }}>
          {previous!.title}
        </Button>
      ) : (
        <span />
      )}
      {open(next) && (
        <Button
          variant={emphasizeNext ? 'contained' : 'outlined'}
          endIcon={<ChevronRight />}
          component={RouterLink}
          to={itemPath(slug, next!)}
          data-testid={next!.kind === 'quiz' ? 'next-quiz' : 'next-lesson'}
          sx={{ textAlign: 'left' }}
        >
          <Box component="span">
            {next!.kind === 'quiz' && (
              <Typography component="span" sx={{ display: 'block', fontSize: '0.8rem', fontWeight: 400, opacity: 0.85 }}>
                {t("Passer le quiz")}
              </Typography>
            )}
            {next!.title}
          </Box>
        </Button>
      )}
    </Stack>
  );
}

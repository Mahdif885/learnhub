import ArticleOutlined from '@mui/icons-material/ArticleOutlined';
import LockOutlined from '@mui/icons-material/LockOutlined';
import PlayCircleOutlined from '@mui/icons-material/PlayCircleOutlined';
import QuizOutlined from '@mui/icons-material/QuizOutlined';
import TextSnippetOutlined from '@mui/icons-material/TextSnippetOutlined';
import { Box, ButtonBase, Typography } from '@mui/material';
import { Link as RouterLink } from 'react-router-dom';
import { formatDuration, plural } from '../../lib/format';
import { tokens } from '../../theme/theme';
import type { CourseModule, LessonType } from '../../types/course';

const ICONS: Record<LessonType, typeof PlayCircleOutlined> = {
  VIDEO: PlayCircleOutlined,
  DOCUMENT: ArticleOutlined,
  TEXT: TextSnippetOutlined,
};

/**
 * The course drawn as a path: one stop per module, lessons hanging from it.
 * The same visual language as the sign-in screen; completed stops will turn saffron
 * once progress tracking lands.
 *
 * @param canOpen whether a lesson link is active (enrolled, editor, or free preview)
 * @param currentLessonId highlights the lesson being viewed
 */
export function CourseOutline({
  slug,
  modules,
  canOpen,
  currentLessonId,
  dense = false,
}: {
  slug: string;
  modules: CourseModule[];
  canOpen: (lesson: { preview: boolean }) => boolean;
  currentLessonId?: number;
  dense?: boolean;
}) {
  if (modules.length === 0) {
    return <Typography color="text.secondary">Le programme de ce cours n'est pas encore disponible.</Typography>;
  }
  return (
    <Box component="ol" sx={{ listStyle: 'none', m: 0, p: 0 }} aria-label="Programme du cours">
      {modules.map((module, index) => {
        const isLast = index === modules.length - 1;
        const seconds = module.lessons.reduce((sum, l) => sum + (l.durationSeconds ?? 0), 0);
        return (
          <Box component="li" key={module.id} sx={{ display: 'grid', gridTemplateColumns: '24px 1fr', columnGap: 1.5 }}>
            <Box sx={{ display: 'flex', flexDirection: 'column', alignItems: 'center' }}>
              <Box
                sx={{
                  mt: 0.75,
                  width: 14,
                  height: 14,
                  borderRadius: '50%',
                  border: 2,
                  borderColor: 'primary.main',
                  bgcolor: 'background.paper',
                }}
              />
              {!isLast && <Box sx={{ flex: 1, width: 2, bgcolor: 'divider', my: 0.5 }} />}
            </Box>
            <Box sx={{ pb: isLast ? 0 : dense ? 2 : 3, minWidth: 0 }}>
              <Typography variant={dense ? 'h6' : 'h5'} component="h3">
                {module.title}
              </Typography>
              {!dense && module.description && (
                <Typography color="text.secondary" sx={{ mt: 0.25 }}>
                  {module.description}
                </Typography>
              )}
              <Typography variant="body2" color="text.secondary" sx={{ mb: 1 }}>
                {plural(module.lessons.length, 'leçon')}
                {seconds > 0 && `, ${formatDuration(seconds)}`}
              </Typography>
              <Box component="ul" sx={{ listStyle: 'none', m: 0, p: 0 }}>
                {module.lessons.map((lesson) => {
                  const Icon = ICONS[lesson.type];
                  const open = canOpen(lesson);
                  const current = lesson.id === currentLessonId;
                  const row = (
                    <Box
                      sx={{
                        display: 'flex',
                        alignItems: 'center',
                        gap: 1.25,
                        width: '100%',
                        py: 0.75,
                        px: 1,
                        borderRadius: 1.5,
                        textAlign: 'left',
                        bgcolor: current ? 'action.selected' : 'transparent',
                        color: open ? 'text.primary' : 'text.secondary',
                      }}
                    >
                      <Icon fontSize="small" sx={{ color: current ? 'primary.main' : 'text.secondary' }} />
                      <Typography sx={{ flex: 1, minWidth: 0, fontWeight: current ? 600 : 400 }} noWrap={dense}>
                        {lesson.title}
                      </Typography>
                      {lesson.preview && !dense && (
                        <Typography variant="body2" sx={{ color: tokens.green, fontWeight: 600 }}>
                          Aperçu gratuit
                        </Typography>
                      )}
                      <Typography variant="body2" color="text.secondary" sx={{ whiteSpace: 'nowrap' }}>
                        {formatDuration(lesson.durationSeconds)}
                      </Typography>
                      {!open && <LockOutlined fontSize="small" aria-label="Réservé aux inscrits" />}
                    </Box>
                  );
                  return (
                    <li key={lesson.id}>
                      {open ? (
                        <ButtonBase
                          component={RouterLink}
                          to={`/learn/${slug}/${lesson.id}`}
                          aria-current={current ? 'page' : undefined}
                          data-testid="outline-lesson"
                          sx={{ width: '100%', borderRadius: 1.5, '&:hover': { bgcolor: 'action.hover' } }}
                        >
                          {row}
                        </ButtonBase>
                      ) : (
                        row
                      )}
                    </li>
                  );
                })}
                {module.quizzes.map((quiz) => {
                  const open = canOpen({ preview: false });
                  const row = (
                    <Box
                      sx={{
                        display: 'flex',
                        alignItems: 'center',
                        gap: 1.25,
                        width: '100%',
                        py: 0.75,
                        px: 1,
                        textAlign: 'left',
                        color: open ? 'text.primary' : 'text.secondary',
                      }}
                    >
                      <QuizOutlined fontSize="small" sx={{ color: 'text.secondary' }} />
                      <Typography sx={{ flex: 1, minWidth: 0 }} noWrap={dense}>
                        {quiz.title}
                      </Typography>
                      <Typography variant="body2" color="text.secondary" sx={{ whiteSpace: 'nowrap' }}>
                        {plural(quiz.questionCount, 'question')}
                      </Typography>
                      {!open && <LockOutlined fontSize="small" aria-label="Réservé aux inscrits" />}
                    </Box>
                  );
                  return (
                    <li key={`quiz-${quiz.id}`}>
                      {open ? (
                        <ButtonBase
                          component={RouterLink}
                          to={`/learn/${slug}/quiz/${quiz.id}`}
                          data-testid="outline-quiz"
                          sx={{ width: '100%', borderRadius: 1.5, '&:hover': { bgcolor: 'action.hover' } }}
                        >
                          {row}
                        </ButtonBase>
                      ) : (
                        row
                      )}
                    </li>
                  );
                })}
              </Box>
            </Box>
          </Box>
        );
      })}
    </Box>
  );
}

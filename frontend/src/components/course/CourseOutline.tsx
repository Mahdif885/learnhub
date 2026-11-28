import { useTranslation } from 'react-i18next';
import ArticleOutlined from '@mui/icons-material/ArticleOutlined';
import CheckCircle from '@mui/icons-material/CheckCircle';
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
 * The course drawn as a path: one stop per module, lessons and quizzes hanging from it.
 * The same visual language as the sign-in screen: saffron marks what the learner has done
 * (completed lessons, passed quizzes, finished modules).
 *
 * @param canOpen whether a lesson link is active (enrolled, editor, or free preview)
 * @param currentLessonId highlights the lesson being viewed
 * @param completedLessonIds / passedQuizIds the learner's progress, empty when not enrolled
 */
export function CourseOutline({
  slug,
  modules,
  canOpen,
  currentLessonId,
  completedLessonIds = [],
  passedQuizIds = [],
  dense = false,
}: {
  slug: string;
  modules: CourseModule[];
  canOpen: (lesson: { preview: boolean }) => boolean;
  currentLessonId?: number;
  completedLessonIds?: number[];
  passedQuizIds?: number[];
  dense?: boolean;
}) {
  const { t } = useTranslation();
  const completed = new Set(completedLessonIds);
  const passed = new Set(passedQuizIds);
  if (modules.length === 0) {
    return <Typography color="text.secondary">{t("Le programme de ce cours n'est pas encore disponible.")}</Typography>;
  }
  return (
    <Box component="ol" sx={{ listStyle: 'none', m: 0, p: 0 }} aria-label={t("Programme du cours")}>
      {modules.map((module, index) => {
        const isLast = index === modules.length - 1;
        const seconds = module.lessons.reduce((sum, l) => sum + (l.durationSeconds ?? 0), 0);
        const items = module.lessons.length + module.quizzes.length;
        const done =
          module.lessons.filter((l) => completed.has(l.id)).length + module.quizzes.filter((q) => passed.has(q.id)).length;
        const state = items > 0 && done === items ? 'done' : done > 0 ? 'started' : 'todo';
        return (
          <Box component="li" key={module.id} sx={{ display: 'grid', gridTemplateColumns: '24px 1fr', columnGap: 1.5 }}>
            <Box sx={{ display: 'flex', flexDirection: 'column', alignItems: 'center' }}>
              <Box
                aria-label={state === 'done' ? t('Module terminé') : undefined}
                sx={{
                  mt: 0.75,
                  width: 14,
                  height: 14,
                  borderRadius: '50%',
                  border: 2,
                  borderColor: state === 'todo' ? 'primary.main' : tokens.saffron,
                  bgcolor: state === 'done' ? tokens.saffron : 'background.paper',
                  boxShadow: state === 'started' ? '0 0 0 4px rgba(232,178,58,0.2)' : 'none',
                }}
              />
              {!isLast && <Box sx={{ flex: 1, width: 2, bgcolor: state === 'done' ? tokens.saffron : 'divider', my: 0.5 }} />}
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
                {done > 0 && `, ${done} sur ${items} terminé${done > 1 ? 's' : ''}`}
              </Typography>
              <Box component="ul" sx={{ listStyle: 'none', m: 0, p: 0 }}>
                {module.lessons.map((lesson) => {
                  const Icon = ICONS[lesson.type];
                  const open = canOpen(lesson);
                  const current = lesson.id === currentLessonId;
                  const isDone = completed.has(lesson.id);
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
                      {isDone ? (
                        <CheckCircle fontSize="small" sx={{ color: tokens.saffron }} aria-label={t("Terminée")} data-testid="lesson-done" />
                      ) : (
                        <Icon fontSize="small" sx={{ color: current ? 'primary.main' : 'text.secondary' }} />
                      )}
                      <Typography sx={{ flex: 1, minWidth: 0, fontWeight: current ? 600 : 400 }} noWrap={dense}>
                        {lesson.title}
                      </Typography>
                      {lesson.preview && !dense && (
                        <Typography variant="body2" sx={{ color: 'primary.main', fontWeight: 600 }}>
                          {t("Aperçu gratuit")}
                        </Typography>
                      )}
                      <Typography variant="body2" color="text.secondary" sx={{ whiteSpace: 'nowrap' }}>
                        {formatDuration(lesson.durationSeconds)}
                      </Typography>
                      {!open && <LockOutlined fontSize="small" aria-label={t("Réservé aux inscrits")} />}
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
                  const isPassed = passed.has(quiz.id);
                  // Quizzes are framed so they read as a checkpoint, not as one more lesson.
                  const row = (
                    <Box
                      sx={{
                        display: 'flex',
                        alignItems: 'center',
                        gap: 1.25,
                        width: '100%',
                        py: 0.75,
                        px: 1,
                        mt: 0.5,
                        textAlign: 'left',
                        borderRadius: 1.5,
                        border: 1,
                        borderColor: isPassed ? tokens.saffron : 'divider',
                        color: open ? 'text.primary' : 'text.secondary',
                      }}
                    >
                      {isPassed ? (
                        <CheckCircle fontSize="small" sx={{ color: tokens.saffron }} />
                      ) : (
                        <QuizOutlined fontSize="small" sx={{ color: open ? 'primary.main' : 'text.secondary' }} />
                      )}
                      <Box sx={{ flex: 1, minWidth: 0 }}>
                        <Typography sx={{ fontWeight: 600 }} noWrap={dense}>
                          {quiz.title}
                        </Typography>
                        {!dense && (
                          <Typography variant="body2" color="text.secondary">
                            {plural(quiz.questionCount, 'question')}, réussite à {quiz.passingScore} %
                          </Typography>
                        )}
                      </Box>
                      {open ? (
                        <Typography variant="body2" sx={{ fontWeight: 600, whiteSpace: 'nowrap', color: isPassed ? 'text.secondary' : 'primary.main' }}>
                          {isPassed ? t('Réussi') : t('Passer le quiz')}
                        </Typography>
                      ) : (
                        <LockOutlined fontSize="small" aria-label={t("Réservé aux inscrits")} />
                      )}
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

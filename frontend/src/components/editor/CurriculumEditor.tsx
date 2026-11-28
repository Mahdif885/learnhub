import Add from '@mui/icons-material/Add';
import ArticleOutlined from '@mui/icons-material/ArticleOutlined';
import DeleteOutlined from '@mui/icons-material/DeleteOutlined';
import DragIndicator from '@mui/icons-material/DragIndicator';
import EditOutlined from '@mui/icons-material/EditOutlined';
import InsightsOutlined from '@mui/icons-material/InsightsOutlined';
import PlayCircleOutlined from '@mui/icons-material/PlayCircleOutlined';
import QuizOutlined from '@mui/icons-material/QuizOutlined';
import TextSnippetOutlined from '@mui/icons-material/TextSnippetOutlined';
import { Alert, Box, Button, Chip, IconButton, Paper, Stack, Tooltip, Typography } from '@mui/material';
import {
  closestCenter,
  DndContext,
  KeyboardSensor,
  PointerSensor,
  useSensor,
  useSensors,
  type DragEndEvent,
} from '@dnd-kit/core';
import {
  arrayMove,
  SortableContext,
  sortableKeyboardCoordinates,
  useSortable,
  verticalListSortingStrategy,
} from '@dnd-kit/sortable';
import { CSS } from '@dnd-kit/utilities';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useState, type ReactNode } from 'react';
import { Link as RouterLink } from 'react-router-dom';
import { parseApiError } from '../../api/client';
import { trainerApi } from '../../api/courses';
import { formatDuration, plural } from '../../lib/format';
import type { CourseDetail, CourseModule, LessonSummary, LessonType } from '../../types/course';
import { ConfirmDialog } from './ConfirmDialog';
import { LessonDialog } from './LessonDialog';
import { ExerciseDialog } from '../exercise/ExerciseDialog';
import CodeOutlined from '@mui/icons-material/CodeOutlined';
import { ModuleDialog } from './ModuleDialog';

const LESSON_ICONS: Record<LessonType, typeof PlayCircleOutlined> = {
  VIDEO: PlayCircleOutlined,
  DOCUMENT: ArticleOutlined,
  TEXT: TextSnippetOutlined,
};

type Pending =
  | { kind: 'module'; module?: CourseModule }
  | { kind: 'lesson'; moduleId: number; lessonId?: number }
  | { kind: 'delete-module'; module: CourseModule }
  | { kind: 'delete-lesson'; lesson: LessonSummary }
  | null;

/**
 * Course program editor: modules and lessons, reordered by drag and drop
 * (mouse, touch, or keyboard: focus the handle, Space, arrows, Space).
 */
export function CurriculumEditor({ course }: { course: CourseDetail }) {
  const queryClient = useQueryClient();
  const courseId = course.summary.id;
  const queryKey = ['trainer-course', courseId];
  const [pending, setPending] = useState<Pending>(null);
  const [error, setError] = useState<string | null>(null);

  const sensors = useSensors(
    useSensor(PointerSensor, { activationConstraint: { distance: 4 } }),
    useSensor(KeyboardSensor, { coordinateGetter: sortableKeyboardCoordinates }),
  );

  const refresh = () => queryClient.invalidateQueries({ queryKey });

  /** Shows the new order immediately, then saves it; reloads the server order if saving fails. */
  const setModules = (modules: CourseModule[]) =>
    queryClient.setQueryData<CourseDetail>(queryKey, (old) => (old ? { ...old, modules } : old));

  const reorderModules = useMutation({
    mutationFn: (ids: number[]) => trainerApi.reorderModules(courseId, ids),
    onError: (e) => {
      setError(parseApiError(e).message);
      void refresh();
    },
  });
  const reorderLessons = useMutation({
    mutationFn: ({ moduleId, ids }: { moduleId: number; ids: number[] }) => trainerApi.reorderLessons(moduleId, ids),
    onError: (e) => {
      setError(parseApiError(e).message);
      void refresh();
    },
  });
  const remove = useMutation({
    mutationFn: async (target: Exclude<Pending, null>) => {
      if (target.kind === 'delete-module') await trainerApi.removeModule(target.module.id);
      if (target.kind === 'delete-lesson') await trainerApi.removeLesson(target.lesson.id);
    },
    onSuccess: () => {
      setPending(null);
      void refresh();
    },
    onError: (e) => {
      setPending(null);
      setError(parseApiError(e).message);
    },
  });

  const onModuleDragEnd = ({ active, over }: DragEndEvent) => {
    if (!over || active.id === over.id) return;
    const from = course.modules.findIndex((m) => m.id === active.id);
    const to = course.modules.findIndex((m) => m.id === over.id);
    const modules = arrayMove(course.modules, from, to);
    setModules(modules);
    reorderModules.mutate(modules.map((m) => m.id));
  };

  const onLessonDragEnd = (module: CourseModule) => ({ active, over }: DragEndEvent) => {
    if (!over || active.id === over.id) return;
    const from = module.lessons.findIndex((l) => l.id === active.id);
    const to = module.lessons.findIndex((l) => l.id === over.id);
    const lessons = arrayMove(module.lessons, from, to);
    setModules(course.modules.map((m) => (m.id === module.id ? { ...m, lessons } : m)));
    reorderLessons.mutate({ moduleId: module.id, ids: lessons.map((l) => l.id) });
  };

  return (
    <Box>
      {error && (
        <Alert severity="error" onClose={() => setError(null)} sx={{ mb: 2 }}>
          {error}
        </Alert>
      )}

      {course.modules.length === 0 ? (
        <Paper variant="outlined" sx={{ p: 4, textAlign: 'center' }}>
          <Typography variant="h4" component="p" sx={{ mb: 1 }}>
            Votre programme est vide
          </Typography>
          <Typography color="text.secondary" sx={{ mb: 3 }}>
            Organisez le cours en modules, puis ajoutez-y des vidéos, des documents ou des leçons écrites.
          </Typography>
          <Button variant="contained" startIcon={<Add />} onClick={() => setPending({ kind: 'module' })} data-testid="add-module">
            Ajouter le premier module
          </Button>
        </Paper>
      ) : (
        <DndContext sensors={sensors} collisionDetection={closestCenter} onDragEnd={onModuleDragEnd}>
          <SortableContext items={course.modules.map((m) => m.id)} strategy={verticalListSortingStrategy}>
            <Stack spacing={2}>
              {course.modules.map((module, index) => (
                <SortableItem key={module.id} id={module.id} label={`Déplacer le module ${module.title}`}>
                  {(handle) => (
                    <Paper variant="outlined" sx={{ p: { xs: 1.5, sm: 2 } }} data-testid="module">
                      <Stack direction="row" spacing={1} sx={{ alignItems: 'flex-start' }}>
                        {handle}
                        <Box sx={{ flex: 1, minWidth: 0, pt: 0.5 }}>
                          <Typography variant="body2" color="text.secondary">
                            Module {index + 1}
                          </Typography>
                          <Typography variant="h5" component="h2">
                            {module.title}
                          </Typography>
                          {module.description && <Typography color="text.secondary">{module.description}</Typography>}
                        </Box>
                        <Tooltip title="Modifier le module">
                          <IconButton onClick={() => setPending({ kind: 'module', module })} aria-label={`Modifier ${module.title}`}>
                            <EditOutlined />
                          </IconButton>
                        </Tooltip>
                        <Tooltip title="Supprimer le module">
                          <IconButton
                            onClick={() => setPending({ kind: 'delete-module', module })}
                            aria-label={`Supprimer ${module.title}`}
                          >
                            <DeleteOutlined />
                          </IconButton>
                        </Tooltip>
                      </Stack>

                      <Box sx={{ pl: { xs: 0, sm: 5 }, mt: 1.5 }}>
                        <DndContext sensors={sensors} collisionDetection={closestCenter} onDragEnd={onLessonDragEnd(module)}>
                          <SortableContext items={module.lessons.map((l) => l.id)} strategy={verticalListSortingStrategy}>
                            <Stack spacing={0.75}>
                              {module.lessons.map((lesson) => (
                                <SortableItem key={lesson.id} id={lesson.id} label={`Déplacer la leçon ${lesson.title}`}>
                                  {(lessonHandle) => (
                                    <LessonRow
                                      lesson={lesson}
                                      handle={lessonHandle}
                                      onEdit={() => setPending({ kind: 'lesson', moduleId: module.id, lessonId: lesson.id })}
                                      onDelete={() => setPending({ kind: 'delete-lesson', lesson })}
                                    />
                                  )}
                                </SortableItem>
                              ))}
                            </Stack>
                          </SortableContext>
                        </DndContext>
                        {module.quizzes.length > 0 && (
                          <Stack spacing={0.75} sx={{ mt: 0.75 }}>
                            {module.quizzes.map((quiz) => (
                              <Stack
                                key={quiz.id}
                                direction="row"
                                spacing={1}
                                data-testid="quiz-row"
                                sx={{ alignItems: 'center', py: 0.5, pl: 1.5, pr: 0.5, borderRadius: 1.5, border: 1, borderColor: 'divider' }}
                              >
                                <QuizOutlined fontSize="small" sx={{ color: 'text.secondary' }} />
                                <Typography sx={{ flex: 1, minWidth: 0 }} noWrap>
                                  {quiz.title}
                                </Typography>
                                <Typography variant="body2" color="text.secondary" sx={{ display: { xs: 'none', sm: 'block' }, whiteSpace: 'nowrap' }}>
                                  {plural(quiz.questionCount, 'question')}, seuil {quiz.passingScore} %
                                </Typography>
                                <Tooltip title="Résultats">
                                  <IconButton size="small" component={RouterLink} to={`/studio/quizzes/${quiz.id}/results`} aria-label={`Résultats de ${quiz.title}`}>
                                    <InsightsOutlined fontSize="small" />
                                  </IconButton>
                                </Tooltip>
                                <IconButton size="small" component={RouterLink} to={`/studio/quizzes/${quiz.id}`} aria-label={`Modifier ${quiz.title}`}>
                                  <EditOutlined fontSize="small" />
                                </IconButton>
                              </Stack>
                            ))}
                          </Stack>
                        )}
                        <Stack direction="row" spacing={1} sx={{ mt: 1, flexWrap: 'wrap' }}>
                          <Button
                            startIcon={<Add />}
                            onClick={() => setPending({ kind: 'lesson', moduleId: module.id })}
                            data-testid="add-lesson"
                          >
                            Ajouter une leçon
                          </Button>
                          <Button
                            startIcon={<Add />}
                            component={RouterLink}
                            to={`/studio/quizzes/new?module=${module.id}&course=${courseId}`}
                            data-testid="add-quiz"
                          >
                            Ajouter un quiz
                          </Button>
                        </Stack>
                      </Box>
                    </Paper>
                  )}
                </SortableItem>
              ))}
            </Stack>
          </SortableContext>
        </DndContext>
      )}

      {course.modules.length > 0 && (
        <Button variant="outlined" startIcon={<Add />} sx={{ mt: 2 }} onClick={() => setPending({ kind: 'module' })} data-testid="add-module">
          Ajouter un module
        </Button>
      )}

      <ModuleDialog
        open={pending?.kind === 'module'}
        initial={pending?.kind === 'module' ? pending.module : undefined}
        onClose={() => setPending(null)}
        onSave={async (title, description) => {
          if (pending?.kind === 'module' && pending.module) {
            await trainerApi.updateModule(pending.module.id, title, description);
          } else {
            await trainerApi.addModule(courseId, title, description);
          }
          await refresh();
        }}
      />

      <LessonDialog
        open={pending?.kind === 'lesson'}
        lessonId={pending?.kind === 'lesson' ? pending.lessonId : undefined}
        onClose={() => setPending(null)}
        onSave={async (payload) => {
          if (pending?.kind !== 'lesson') return;
          if (pending.lessonId) {
            await trainerApi.updateLesson(pending.lessonId, payload);
            await queryClient.invalidateQueries({ queryKey: ['trainer-lesson', pending.lessonId] });
          } else {
            await trainerApi.addLesson(pending.moduleId, payload);
          }
          await refresh();
        }}
      />

      <ConfirmDialog
        open={pending?.kind === 'delete-module' || pending?.kind === 'delete-lesson'}
        title={pending?.kind === 'delete-module' ? 'Supprimer ce module ?' : 'Supprimer cette leçon ?'}
        message={
          pending?.kind === 'delete-module'
            ? `« ${pending.module.title} » sera supprimé avec ses ${plural(pending.module.lessons.length, 'leçon')} et ses quiz. La progression des apprenants sur ces leçons sera perdue.`
            : pending?.kind === 'delete-lesson'
              ? `« ${pending.lesson.title} » sera supprimée. La progression des apprenants sur cette leçon sera perdue.`
              : ''
        }
        confirmLabel="Supprimer"
        pending={remove.isPending}
        onConfirm={() => pending && remove.mutate(pending)}
        onClose={() => setPending(null)}
      />
    </Box>
  );
}

/** Sortable wrapper; the child receives the drag handle so the rest of the row stays clickable. */
function SortableItem({ id, label, children }: { id: number; label: string; children: (handle: ReactNode) => ReactNode }) {
  const { attributes, listeners, setNodeRef, setActivatorNodeRef, transform, transition, isDragging } = useSortable({ id });
  const handle = (
    <IconButton
      ref={setActivatorNodeRef}
      size="small"
      aria-label={label}
      {...attributes}
      {...listeners}
      sx={{ cursor: isDragging ? 'grabbing' : 'grab', touchAction: 'none', mt: 0.25 }}
    >
      <DragIndicator />
    </IconButton>
  );
  return (
    <Box
      ref={setNodeRef}
      sx={{
        transform: CSS.Transform.toString(transform),
        transition,
        position: 'relative',
        zIndex: isDragging ? 2 : 'auto',
        opacity: isDragging ? 0.85 : 1,
      }}
    >
      {children(handle)}
    </Box>
  );
}

function LessonRow({
  lesson,
  handle,
  onEdit,
  onDelete,
}: {
  lesson: LessonSummary;
  handle: ReactNode;
  onEdit: () => void;
  onDelete: () => void;
}) {
  const Icon = LESSON_ICONS[lesson.type];
  const [exercise, setExercise] = useState(false);
  return (
    <Stack
      direction="row"
      spacing={1}
      data-testid="lesson-row"
      sx={{ alignItems: 'center', py: 0.5, px: 0.5, borderRadius: 1.5, bgcolor: 'action.hover' }}
    >
      {handle}
      <Icon fontSize="small" sx={{ color: 'text.secondary' }} />
      <Typography sx={{ flex: 1, minWidth: 0 }} noWrap>
        {lesson.title}
      </Typography>
      {lesson.preview && <Chip size="small" label="Aperçu" variant="outlined" color="primary" />}
      {lesson.type !== 'TEXT' && !lesson.hasMedia && <Chip size="small" label="Fichier manquant" color="warning" />}
      <Typography variant="body2" color="text.secondary" sx={{ display: { xs: 'none', sm: 'block' }, whiteSpace: 'nowrap' }}>
        {formatDuration(lesson.durationSeconds)}
      </Typography>
      <Tooltip title="Exercice de code">
        <IconButton size="small" onClick={() => setExercise(true)} aria-label={`Exercice de code de ${lesson.title}`}>
          <CodeOutlined fontSize="small" />
        </IconButton>
      </Tooltip>
      <IconButton size="small" onClick={onEdit} aria-label={`Modifier ${lesson.title}`}>
        <EditOutlined fontSize="small" />
      </IconButton>
      <IconButton size="small" onClick={onDelete} aria-label={`Supprimer ${lesson.title}`}>
        <DeleteOutlined fontSize="small" />
      </IconButton>
      {exercise && <ExerciseDialog lessonId={lesson.id} lessonTitle={lesson.title} onClose={() => setExercise(false)} />}
    </Stack>
  );
}

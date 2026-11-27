import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useCallback, useEffect, useRef } from 'react';
import { catalogApi, sendProgressOnExit, type ProgressUpdate } from '../api/courses';
import type { CourseDetail, Lesson } from '../types/course';

const FLUSH_EVERY_MS = 30_000;
/** A video watched up to this share counts as completed (credits and outros are often skipped). */
const VIDEO_DONE_RATIO = 0.9;

/**
 * Follows the learner in a lesson: time spent while the tab is visible, video position for resuming,
 * completion (manual, or automatic near the end of a video). Saves every 30 s and when leaving.
 * Does nothing when the viewer is not enrolled (lesson.progress is null).
 */
export function useLessonTracking(lesson: Lesson | undefined, slug: string) {
  const queryClient = useQueryClient();
  const lessonId = lesson?.id;
  const tracked = Boolean(lesson?.progress);
  const completed = lesson?.progress?.completed ?? false;

  const position = useRef<number | null>(null);
  const savedPosition = useRef<number | null>(null);
  const spent = useRef(0);
  const autoCompleted = useRef(false);

  const save = useMutation({
    mutationFn: ({ id, update }: { id: number; update: ProgressUpdate }) => catalogApi.updateProgress(id, update),
    onSuccess: (result, { id }) => {
      queryClient.setQueryData<CourseDetail>(['course', slug], (old) => (old ? { ...old, progress: result.course } : old));
      queryClient.setQueryData<Lesson>(['lesson', id], (old) => (old ? { ...old, progress: result.lesson } : old));
      void queryClient.invalidateQueries({ queryKey: ['enrollments'] });
      if (result.course.status === 'COMPLETED') void queryClient.invalidateQueries({ queryKey: ['certificates'] });
    },
  });
  const { mutate } = save;

  /** What changed since the last save, or null when nothing did. */
  const pendingUpdate = useCallback((): ProgressUpdate | null => {
    const update: ProgressUpdate = {};
    if (spent.current > 0) update.secondsSpent = Math.min(600, Math.round(spent.current));
    if (position.current !== null && position.current !== savedPosition.current) update.positionSeconds = Math.floor(position.current);
    return Object.keys(update).length > 0 ? update : null;
  }, []);

  const markSaved = useCallback((update: ProgressUpdate) => {
    if (update.secondsSpent) spent.current = 0;
    if (update.positionSeconds !== undefined) savedPosition.current = update.positionSeconds;
  }, []);

  // Count visible time, save periodically, and save once more when leaving the lesson or the page.
  useEffect(() => {
    if (!tracked || lessonId === undefined) return;
    autoCompleted.current = false;
    position.current = null;
    savedPosition.current = null;
    spent.current = 0;

    const tick = setInterval(() => {
      if (document.visibilityState === 'visible') spent.current += 1;
    }, 1000);
    const flush = setInterval(() => {
      const update = pendingUpdate();
      if (update) {
        markSaved(update);
        mutate({ id: lessonId, update });
      }
    }, FLUSH_EVERY_MS);
    const onExit = () => {
      const update = pendingUpdate();
      if (update) {
        markSaved(update);
        sendProgressOnExit(lessonId, update);
      }
    };
    window.addEventListener('pagehide', onExit);
    return () => {
      clearInterval(tick);
      clearInterval(flush);
      window.removeEventListener('pagehide', onExit);
      onExit();
    };
  }, [tracked, lessonId, mutate, pendingUpdate, markSaved]);

  const setCompleted = useCallback(
    (value: boolean) => {
      if (lessonId === undefined) return;
      const update: ProgressUpdate = { ...(pendingUpdate() ?? {}), completed: value };
      markSaved(update);
      mutate({ id: lessonId, update });
    },
    [lessonId, mutate, pendingUpdate, markSaved],
  );

  /** Called by the video player on every time update. */
  const onVideoTime = useCallback(
    (current: number, duration: number) => {
      position.current = current;
      if (tracked && !completed && !autoCompleted.current && duration > 0 && current / duration >= VIDEO_DONE_RATIO) {
        autoCompleted.current = true;
        setCompleted(true);
      }
    },
    [tracked, completed, setCompleted],
  );

  return {
    tracked,
    completed,
    setCompleted,
    saving: save.isPending,
    onVideoTime,
    resumeAt: lesson?.progress?.lastPositionSeconds ?? 0,
  };
}

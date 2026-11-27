import type { CourseDetail, LessonSummary } from '../types/course';

/** Lessons in reading order across modules. */
export function orderedLessons(course: CourseDetail): LessonSummary[] {
  return course.modules.flatMap((module) => module.lessons);
}

/** One step of the program: a lesson or a quiz. */
export interface ProgramItem {
  kind: 'lesson' | 'quiz';
  id: number;
  title: string;
  preview: boolean;
}

/** The program in order: in each module, its lessons then its quizzes. */
export function programItems(course: CourseDetail): ProgramItem[] {
  return course.modules.flatMap((module) => [
    ...module.lessons.map((l) => ({ kind: 'lesson' as const, id: l.id, title: l.title, preview: l.preview })),
    ...module.quizzes.map((q) => ({ kind: 'quiz' as const, id: q.id, title: q.title, preview: false })),
  ]);
}

export function itemPath(slug: string, item: ProgramItem): string {
  return item.kind === 'quiz' ? `/learn/${slug}/quiz/${item.id}` : `/learn/${slug}/${item.id}`;
}

/** Whether the viewer may open a lesson of this course (same rule as CourseAccess on the server). */
export function canOpenLesson(course: CourseDetail, lesson: { preview: boolean }): boolean {
  if (course.canEdit) return true;
  if (course.summary.status !== 'PUBLISHED') return false;
  return lesson.preview || course.enrolled;
}

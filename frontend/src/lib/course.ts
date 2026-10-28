import type { CourseDetail, LessonSummary } from '../types/course';

/** Lessons in reading order across modules. */
export function orderedLessons(course: CourseDetail): LessonSummary[] {
  return course.modules.flatMap((module) => module.lessons);
}

/** Whether the viewer may open a lesson of this course (same rule as CourseAccess on the server). */
export function canOpenLesson(course: CourseDetail, lesson: { preview: boolean }): boolean {
  if (course.canEdit) return true;
  if (course.summary.status !== 'PUBLISHED') return false;
  return lesson.preview || course.enrolled;
}

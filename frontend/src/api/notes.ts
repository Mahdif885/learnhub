import type { CourseSummary } from '../types/course';
import { api } from './client';

export interface LessonNote {
  lessonId: number;
  lessonTitle: string;
  content: string;
  updatedAt: string | null;
}

export const noteApi = {
  get: (lessonId: number) => api.get<LessonNote>(`/lessons/${lessonId}/note`).then((r) => r.data),
  save: (lessonId: number, content: string) => api.put<LessonNote>(`/lessons/${lessonId}/note`, { content }).then((r) => r.data),
  forCourse: (courseId: number) => api.get<LessonNote[]>('/me/notes', { params: { courseId } }).then((r) => r.data),
};

export const relatedApi = {
  forCourse: (slug: string) => api.get<CourseSummary[]>(`/courses/${slug}/related`).then((r) => r.data),
};

import { api, tokenStorage } from './client';
import type {
  PublicStats,
  Category,
  CourseDetail,
  CourseModule,
  CoursePayload,
  CourseSummary,
  Enrollment,
  Lesson,
  LessonPayload,
  LessonProgress,
  CourseOutline,
  CourseOutlineRequest,
  CourseProgress,
  CourseReadiness,
  MediaFile,
  Page,
} from '../types/course';

export interface CatalogFilters {
  q?: string;
  category?: string;
  level?: string;
  /** free or paid */
  price?: string;
  /** newest (default), popular, rating or price */
  sort?: string;
  page?: number;
  size?: number;
}

/** Platform figures for the public home page. */
export const publicApi = {
  stats: () => api.get<PublicStats>('/public/stats').then((r) => r.data),
};

/** Public catalog and learner actions. */
export const catalogApi = {
  categories: () => api.get<Category[]>('/categories').then((r) => r.data),
  search: (filters: CatalogFilters) =>
    api.get<Page<CourseSummary>>('/courses', { params: clean(filters) }).then((r) => r.data),
  bySlug: (slug: string) => api.get<CourseDetail>(`/courses/${encodeURIComponent(slug)}`).then((r) => r.data),
  enroll: (courseId: number) => api.post<Enrollment>(`/courses/${courseId}/enroll`).then((r) => r.data),
  lesson: (lessonId: number) => api.get<Lesson>(`/lessons/${lessonId}`).then((r) => r.data),
  myEnrollments: () => api.get<Enrollment[]>('/me/enrollments').then((r) => r.data),
  updateProgress: (lessonId: number, update: ProgressUpdate) =>
    api.put<{ lesson: LessonProgress; course: CourseProgress }>(`/lessons/${lessonId}/progress`, update).then((r) => r.data),
};

export interface ProgressUpdate {
  positionSeconds?: number;
  secondsSpent?: number;
  completed?: boolean;
}

/**
 * Last-chance save when the learner leaves the page: a keepalive request survives the navigation,
 * unlike a normal axios call.
 */
export function sendProgressOnExit(lessonId: number, update: ProgressUpdate) {
  const token = tokenStorage.get();
  if (!token) return;
  try {
    void fetch(`${import.meta.env.VITE_API_URL || '/api'}/lessons/${lessonId}/progress`, {
      method: 'PUT',
      keepalive: true,
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` },
      body: JSON.stringify(update),
    });
  } catch {
    /* best effort */
  }
}

/** Course authoring (trainers and admins). */
export const trainerApi = {
  myCourses: () => api.get<CourseSummary[]>('/trainer/courses').then((r) => r.data),
  course: (id: number) => api.get<CourseDetail>(`/trainer/courses/${id}`).then((r) => r.data),
  create: (payload: CoursePayload) => api.post<CourseDetail>('/trainer/courses', payload).then((r) => r.data),
  update: (id: number, payload: CoursePayload) =>
    api.put<CourseDetail>(`/trainer/courses/${id}`, payload).then((r) => r.data),
  remove: (id: number) => api.delete(`/trainer/courses/${id}`),
  /** AI: the plan of a course from a topic. Nothing is saved; the local model can take a minute or two. */
  outline: (request: CourseOutlineRequest) =>
    api.post<CourseOutline>('/trainer/courses/outline', request, { timeout: 5 * 60_000 }).then((r) => r.data),
  createFromOutline: (outline: CourseOutline) =>
    api.post<CourseDetail>('/trainer/courses/from-outline', outline).then((r) => r.data),
  readiness: (id: number) => api.get<CourseReadiness>(`/trainer/courses/${id}/readiness`).then((r) => r.data),
  publish: (id: number) => api.post<CourseDetail>(`/trainer/courses/${id}/publish`).then((r) => r.data),
  unpublish: (id: number) => api.post<CourseDetail>(`/trainer/courses/${id}/unpublish`).then((r) => r.data),

  addModule: (courseId: number, title: string, description: string | null) =>
    api.post<CourseModule>(`/trainer/courses/${courseId}/modules`, { title, description }).then((r) => r.data),
  updateModule: (moduleId: number, title: string, description: string | null) =>
    api.put<CourseModule>(`/trainer/modules/${moduleId}`, { title, description }).then((r) => r.data),
  removeModule: (moduleId: number) => api.delete(`/trainer/modules/${moduleId}`),
  reorderModules: (courseId: number, ids: number[]) =>
    api.put<CourseModule[]>(`/trainer/courses/${courseId}/modules/order`, { ids }).then((r) => r.data),

  lesson: (lessonId: number) => api.get<Lesson>(`/trainer/lessons/${lessonId}`).then((r) => r.data),
  addLesson: (moduleId: number, payload: LessonPayload) =>
    api.post<Lesson>(`/trainer/modules/${moduleId}/lessons`, payload).then((r) => r.data),
  updateLesson: (lessonId: number, payload: LessonPayload) =>
    api.put<Lesson>(`/trainer/lessons/${lessonId}`, payload).then((r) => r.data),
  removeLesson: (lessonId: number) => api.delete(`/trainer/lessons/${lessonId}`),
  reorderLessons: (moduleId: number, ids: number[]) =>
    api.put<CourseModule>(`/trainer/modules/${moduleId}/lessons/order`, { ids }).then((r) => r.data),
};

/** Uploads a file to MinIO through the API, reporting progress from 0 to 100. */
export function uploadMedia(file: File, onProgress?: (percent: number) => void, signal?: AbortSignal) {
  const form = new FormData();
  form.append('file', file);
  return api
    .post<MediaFile>('/media', form, {
      timeout: 0, // large videos can take minutes
      signal,
      onUploadProgress: (event) => {
        if (onProgress && event.total) onProgress(Math.round((event.loaded / event.total) * 100));
      },
    })
    .then((r) => r.data);
}

function clean(filters: CatalogFilters) {
  return Object.fromEntries(Object.entries(filters).filter(([, value]) => value !== undefined && value !== ''));
}

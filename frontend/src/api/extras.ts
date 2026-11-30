import type { Page } from '../types/course';
import type { AdminReview, Announcement, AnnouncementList, LiveClass, LiveClassList, LiveClassPayload, TrainerProfile } from '../types/extras';
import { api } from './client';

export const trainerProfileApi = {
  get: (id: number) => api.get<TrainerProfile>(`/public/trainers/${id}`).then((r) => r.data),
};

export const announcementApi = {
  list: (courseId: number) => api.get<AnnouncementList>(`/courses/${courseId}/announcements`).then((r) => r.data),
  post: (courseId: number, title: string, body: string, email: boolean) =>
    api.post<Announcement>(`/courses/${courseId}/announcements`, { title, body, email }).then((r) => r.data),
  remove: (courseId: number, id: number) => api.delete(`/courses/${courseId}/announcements/${id}`),
};

export const liveClassApi = {
  list: (courseId: number) => api.get<LiveClassList>(`/courses/${courseId}/live-classes`).then((r) => r.data),
  schedule: (courseId: number, payload: LiveClassPayload) =>
    api.post<LiveClass>(`/courses/${courseId}/live-classes`, payload).then((r) => r.data),
  cancel: (courseId: number, id: number) => api.delete(`/courses/${courseId}/live-classes/${id}`),
  /** Classes to come in the courses the learner follows */
  mine: () => api.get<LiveClass[]>('/me/live-classes').then((r) => r.data),
};

export const moderationApi = {
  reviews: (q: string, page: number) =>
    api.get<Page<AdminReview>>('/admin/reviews', { params: { q: q || undefined, page, size: 20 } }).then((r) => r.data),
  removeReview: (id: number, reason: string) => api.delete(`/admin/reviews/${id}`, { params: { reason: reason || undefined } }),
};

import { api } from './client';
import type { NotificationList, Role } from '../types';
import type { Category, Page } from '../types/course';
import type { AdminStats, AdminUser, CourseFunnel, CourseLearner, LearnerDashboard, TrainerDashboard } from '../types/dashboard';

export const dashboardApi = {
  learner: () => api.get<LearnerDashboard>('/me/dashboard').then((r) => r.data),
  trainer: () => api.get<TrainerDashboard>('/trainer/dashboard').then((r) => r.data),
  courseLearners: (courseId: number) => api.get<CourseLearner[]>(`/trainer/courses/${courseId}/learners`).then((r) => r.data),
  courseFunnel: (courseId: number) => api.get<CourseFunnel>(`/trainer/courses/${courseId}/funnel`).then((r) => r.data),
};

export const notificationApi = {
  list: (limit = 30) => api.get<NotificationList>('/me/notifications', { params: { limit } }).then((r) => r.data),
  markAllRead: () => api.post('/me/notifications/read-all'),
};

export const adminApi = {
  stats: () => api.get<AdminStats>('/admin/stats').then((r) => r.data),
  users: (params: { q?: string; role?: string; page?: number; size?: number }) =>
    api
      .get<Page<AdminUser>>('/admin/users', {
        params: Object.fromEntries(Object.entries(params).filter(([, v]) => v !== undefined && v !== '')),
      })
      .then((r) => r.data),
  updateUser: (id: number, update: { role?: Role; enabled?: boolean }) =>
    api.patch<AdminUser>(`/admin/users/${id}`, update).then((r) => r.data),
  createCategory: (name: string) => api.post<Category>('/admin/categories', { name }).then((r) => r.data),
  renameCategory: (id: number, name: string) => api.put<Category>(`/admin/categories/${id}`, { name }).then((r) => r.data),
  deleteCategory: (id: number) => api.delete(`/admin/categories/${id}`),
};

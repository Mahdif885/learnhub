import type { Review, ReviewList } from '../types/course';
import { api } from './client';

export const reviewApi = {
  list: (courseId: number) => api.get<ReviewList>(`/courses/${courseId}/reviews`).then((r) => r.data),
  save: (courseId: number, rating: number, comment: string) =>
    api.put<Review>(`/courses/${courseId}/reviews/mine`, { rating, comment: comment.trim() || null }).then((r) => r.data),
  remove: (courseId: number) => api.delete(`/courses/${courseId}/reviews/mine`),
};

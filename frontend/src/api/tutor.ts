import type { TutorMessage, TutorQuestionAccepted, TutorStatus } from '../types/tutor';
import { api } from './client';

export const tutorApi = {
  status: () => api.get<TutorStatus>('/tutor/status').then((r) => r.data),
  messages: (courseId: number) => api.get<TutorMessage[]>(`/tutor/courses/${courseId}/messages`).then((r) => r.data),
  ask: (courseId: number, question: string, lessonId?: number) =>
    api.post<TutorQuestionAccepted>(`/tutor/courses/${courseId}/messages`, { question, lessonId }).then((r) => r.data),
  clear: (courseId: number) => api.delete(`/tutor/courses/${courseId}/messages`),
};

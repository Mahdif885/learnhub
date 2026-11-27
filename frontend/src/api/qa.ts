import type { Answer, InboxItem, Question, QuestionList } from '../types/qa';
import { api } from './client';

export const qaApi = {
  list: (lessonId: number, sort: 'recent' | 'votes') =>
    api.get<QuestionList>(`/lessons/${lessonId}/questions`, { params: { sort } }).then((r) => r.data),
  ask: (lessonId: number, title: string, body: string) =>
    api.post<Question>(`/lessons/${lessonId}/questions`, { title, body }).then((r) => r.data),
  answer: (questionId: number, body: string) => api.post<Answer>(`/questions/${questionId}/answers`, { body }).then((r) => r.data),
  vote: (questionId: number) => api.post<{ votes: number; voted: boolean }>(`/questions/${questionId}/vote`).then((r) => r.data),
  accept: (questionId: number, answerId: number) =>
    api.post<Question>(`/questions/${questionId}/answers/${answerId}/accept`).then((r) => r.data),
  removeQuestion: (questionId: number) => api.delete(`/questions/${questionId}`),
  removeAnswer: (questionId: number, answerId: number) => api.delete(`/questions/${questionId}/answers/${answerId}`),
  inbox: (unanswered: boolean) => api.get<InboxItem[]>('/questions/inbox', { params: { unanswered } }).then((r) => r.data),
};

import { api } from './client';
import type { Attempt, AttemptResult, AttemptState, QuizEditor, QuizInfo, QuizPayload, QuizResults } from '../types/quiz';

export const quizApi = {
  info: (quizId: number) => api.get<QuizInfo>(`/quizzes/${quizId}`).then((r) => r.data),
  start: (quizId: number) => api.post<Attempt>(`/quizzes/${quizId}/attempts`).then((r) => r.data),
  attempt: (attemptId: number) => api.get<AttemptState>(`/attempts/${attemptId}`).then((r) => r.data),
  submit: (attemptId: number, answers: Record<number, number[]>) =>
    api
      .post<AttemptResult>(`/attempts/${attemptId}/submit`, {
        answers: Object.entries(answers).map(([questionId, choiceIds]) => ({ questionId: Number(questionId), choiceIds })),
      })
      .then((r) => r.data),
};

export const trainerQuizApi = {
  get: (quizId: number) => api.get<QuizEditor>(`/trainer/quizzes/${quizId}`).then((r) => r.data),
  create: (moduleId: number, payload: QuizPayload) =>
    api.post<QuizEditor>(`/trainer/modules/${moduleId}/quizzes`, payload).then((r) => r.data),
  update: (quizId: number, payload: QuizPayload) =>
    api.put<QuizEditor>(`/trainer/quizzes/${quizId}`, payload).then((r) => r.data),
  remove: (quizId: number) => api.delete(`/trainer/quizzes/${quizId}`),
  results: (quizId: number) => api.get<QuizResults>(`/trainer/quizzes/${quizId}/results`).then((r) => r.data),
};

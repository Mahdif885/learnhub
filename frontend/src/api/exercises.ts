import { api } from './client';

export interface LearnerExercise {
  lessonId: number;
  exists: boolean;
  instructions: string | null;
  starterCode: string | null;
  tests: string | null;
  myCode: string | null;
  passed: boolean;
  solution: string | null;
}

export interface ExercisePayload {
  instructions: string;
  starterCode: string;
  tests: string;
  solution: string | null;
}

export const exerciseApi = {
  forLesson: (lessonId: number) => api.get<LearnerExercise>(`/lessons/${lessonId}/exercise`).then((r) => r.data),
  submit: (lessonId: number, code: string, passed: boolean) =>
    api.put<LearnerExercise>(`/lessons/${lessonId}/exercise/submission`, { code, passed }).then((r) => r.data),

  forTrainer: (lessonId: number) => api.get<ExercisePayload & { lessonId: number }>(`/trainer/lessons/${lessonId}/exercise`).then((r) => r.data),
  save: (lessonId: number, payload: ExercisePayload) => api.put(`/trainer/lessons/${lessonId}/exercise`, payload).then((r) => r.data),
  remove: (lessonId: number) => api.delete(`/trainer/lessons/${lessonId}/exercise`),
};

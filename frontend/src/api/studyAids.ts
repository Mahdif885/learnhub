import { api } from './client';

export interface Flashcard {
  question: string;
  answer: string;
}

export interface StudyAid {
  lessonId: number;
  available: boolean;
  stale: boolean;
  canGenerate: boolean;
  summary: string | null;
  keyPoints: string[];
  flashcards: Flashcard[];
  model: string | null;
  generatedAt: string | null;
}

export const studyAidApi = {
  get: (lessonId: number) => api.get<StudyAid>(`/lessons/${lessonId}/study-aid`).then((r) => r.data),
  // A local model on a CPU can take a minute or two
  generate: (lessonId: number) => api.post<StudyAid>(`/lessons/${lessonId}/study-aid`, null, { timeout: 240_000 }).then((r) => r.data),
};

import { api } from './client';

export type LiveState = 'LOBBY' | 'QUESTION' | 'REVEAL' | 'ENDED';

export interface LiveChoice {
  id: number;
  text: string;
  /** Null until revealed (always known on the trainer's screen) */
  correct: boolean | null;
  count: number | null;
}

export interface LiveQuestion {
  index: number;
  text: string;
  type: 'SINGLE_CHOICE' | 'MULTIPLE_CHOICE' | 'TRUE_FALSE';
  choices: LiveChoice[];
  explanation: string | null;
}

export interface LiveHostView {
  code: string;
  quizId: number;
  quizTitle: string;
  state: LiveState;
  questionIndex: number;
  questionCount: number;
  participants: { id: string; nickname: string }[];
  answered: number;
  question: LiveQuestion | null;
  summary: { index: number; text: string; answered: number; correct: number }[];
  version: number;
}

export interface LivePlayerView {
  code: string;
  quizTitle: string;
  state: LiveState;
  questionIndex: number;
  questionCount: number;
  participantCount: number;
  nickname: string | null;
  joined: boolean;
  question: LiveQuestion | null;
  myChoiceIds: number[];
  myResult: 'CORRECT' | 'WRONG' | 'NONE' | null;
  version: number;
}

export const liveApi = {
  start: (quizId: number) => api.post<LiveHostView>('/live/sessions', { quizId }).then((r) => r.data),
  host: (code: string) => api.get<LiveHostView>(`/live/sessions/${code}`).then((r) => r.data),
  next: (code: string) => api.post<LiveHostView>(`/live/sessions/${code}/next`).then((r) => r.data),
  reveal: (code: string) => api.post<LiveHostView>(`/live/sessions/${code}/reveal`).then((r) => r.data),
  end: (code: string) => api.post<LiveHostView>(`/live/sessions/${code}/end`).then((r) => r.data),
  remove: (code: string, participantId: string) =>
    api.post<LiveHostView>(`/live/sessions/${code}/participants/${participantId}/remove`).then((r) => r.data),

  play: (code: string, participantId: string | null) =>
    api.get<LivePlayerView>(`/live/play/${code}`, { params: participantId ? { participantId } : {} }).then((r) => r.data),
  join: (code: string, nickname: string) =>
    api.post<{ participantId: string; nickname: string }>(`/live/play/${code}/join`, { nickname }).then((r) => r.data),
  answer: (code: string, participantId: string, questionIndex: number, choiceIds: number[]) =>
    api.post<LivePlayerView>(`/live/play/${code}/answer`, { participantId, questionIndex, choiceIds }).then((r) => r.data),
};

/** Letters shown on the choices, on the projector and on the phones alike. */
export const CHOICE_LETTERS = ['A', 'B', 'C', 'D', 'E', 'F', 'G', 'H'];

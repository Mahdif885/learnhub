export type TutorRole = 'USER' | 'ASSISTANT';

export interface TutorMessage {
  id: number;
  role: TutorRole;
  content: string;
  lessonId: number | null;
  createdAt: string;
}

export interface TutorStatus {
  enabled: boolean;
  /** "ollama" (local model) or "claude" */
  provider: string;
  model: string;
  maxQuestionLength: number;
}

export interface TutorQuestionAccepted {
  question: TutorMessage;
  replyId: string;
}

/** Pushed on /user/queue/tutor while the answer is written. */
export interface TutorStreamEvent {
  replyId: string;
  courseId: number;
  type: 'DELTA' | 'DONE' | 'ERROR';
  text: string | null;
  message: TutorMessage | null;
}

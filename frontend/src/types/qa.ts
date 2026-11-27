export interface QaAuthor {
  name: string;
  /** TRAINER: the course trainer; ADMIN: an administrator; null: a learner */
  badge: 'TRAINER' | 'ADMIN' | null;
}

export interface Answer {
  id: number;
  body: string;
  author: QaAuthor;
  createdAt: string;
  accepted: boolean;
  mine: boolean;
  canDelete: boolean;
}

export interface Question {
  id: number;
  lessonId: number;
  title: string;
  body: string;
  author: QaAuthor;
  createdAt: string;
  votes: number;
  voted: boolean;
  mine: boolean;
  canDelete: boolean;
  canAccept: boolean;
  resolved: boolean;
  answeredByTrainer: boolean;
  answers: Answer[];
}

export interface QuestionList {
  items: Question[];
  canAsk: boolean;
  canModerate: boolean;
}

export interface InboxItem {
  questionId: number;
  title: string;
  body: string;
  authorName: string;
  createdAt: string;
  courseId: number;
  courseTitle: string;
  courseSlug: string;
  lessonId: number;
  lessonTitle: string;
  answerCount: number;
  answered: boolean;
}

export interface QaEvent {
  type: 'QUESTION_CREATED' | 'QUESTION_DELETED' | 'ANSWER_CREATED' | 'ANSWER_DELETED' | 'ACCEPTED' | 'VOTED';
  lessonId: number;
  questionId: number;
}

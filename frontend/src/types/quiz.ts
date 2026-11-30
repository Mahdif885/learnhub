/** Mirrors com.learnhub.dto.quiz. */

export type QuestionType = 'SINGLE_CHOICE' | 'MULTIPLE_CHOICE' | 'TRUE_FALSE';
export type AttemptStatus = 'IN_PROGRESS' | 'SUBMITTED' | 'EXPIRED';

export interface ChoicePayload {
  id: number | null;
  text: string;
  correct: boolean;
}

export interface QuestionPayload {
  id: number | null;
  text: string;
  type: QuestionType;
  points: number;
  explanation: string | null;
  choices: ChoicePayload[];
}

export interface QuizPayload {
  title: string;
  description: string | null;
  timeLimitSeconds: number | null;
  maxAttempts: number | null;
  passingScore: number;
  shuffleQuestions: boolean;
  showCorrection: boolean;
  questions: QuestionPayload[];
}

export interface QuizEditor extends Omit<QuizPayload, 'questions'> {
  id: number;
  moduleId: number;
  moduleTitle: string;
  courseId: number;
  courseTitle: string;
  courseSlug: string;
  hasAttempts: boolean;
  questions: (Omit<QuestionPayload, 'id' | 'choices'> & { id: number; choices: (ChoicePayload & { id: number })[] })[];
}

export interface AttemptSummary {
  id: number;
  attemptNumber: number;
  status: AttemptStatus;
  startedAt: string;
  submittedAt: string | null;
  score: number | null;
  maxScore: number | null;
  percentage: number | null;
  passed: boolean | null;
}

export interface QuizInfo {
  id: number;
  title: string;
  description: string | null;
  courseId: number;
  courseSlug: string;
  courseTitle: string;
  moduleTitle: string;
  questionCount: number;
  totalPoints: number;
  timeLimitSeconds: number | null;
  maxAttempts: number | null;
  passingScore: number;
  attemptsUsed: number;
  attemptsLeft: number | null;
  bestPercentage: number | null;
  passed: boolean;
  inProgressAttemptId: number | null;
  canStart: boolean;
  blockedReason: string | null;
  attempts: AttemptSummary[];
}

export interface AttemptChoice {
  id: number;
  text: string;
}

export interface AttemptQuestion {
  id: number;
  text: string;
  type: QuestionType;
  points: number;
  choices: AttemptChoice[];
}

export interface Attempt {
  id: number;
  quizId: number;
  quizTitle: string;
  attemptNumber: number;
  startedAt: string;
  deadline: string | null;
  serverTime: string;
  questions: AttemptQuestion[];
}

export interface QuestionResult {
  id: number;
  text: string;
  type: QuestionType;
  points: number;
  earnedPoints: number;
  correct: boolean;
  selectedChoiceIds: number[];
  correctChoiceIds: number[] | null;
  explanation: string | null;
  choices: AttemptChoice[];
}

export interface AttemptResult {
  attempt: AttemptSummary;
  quizId: number;
  quizTitle: string;
  courseSlug: string;
  passingScore: number;
  showCorrection: boolean;
  questions: QuestionResult[];
}

export interface AttemptState {
  status: AttemptStatus;
  inProgress: Attempt | null;
  result: AttemptResult | null;
}

export type QuestionAlert = 'TOO_EASY' | 'TOO_HARD' | 'STRONG_DISTRACTOR' | 'NOT_DISCRIMINATING';

/** Item analysis of one question, from the graded attempts. */
export interface QuestionStat {
  questionId: number;
  text: string;
  /** Share of correct answers, 0 to 100 */
  successRate: number | null;
  type: QuestionType;
  /** Graded attempts that answered this question */
  answers: number;
  choices: { choiceId: number; text: string; correct: boolean; picked: number; share: number }[];
  /** Best half minus the other half, -1 to 1; null under {@code analysisFrom} attempts */
  discrimination: number | null;
  alerts: QuestionAlert[];
}

export interface QuizResults {
  quizId: number;
  title: string;
  courseId: number;
  courseTitle: string;
  passingScore: number;
  attemptCount: number;
  learnerCount: number;
  averagePercentage: number | null;
  passRate: number | null;
  /** Graded attempts needed before the discrimination index and the alerts are computed */
  analysisFrom: number;
  questions: QuestionStat[];
  attempts: { learnerName: string; learnerEmail: string; attempt: AttemptSummary }[];
}

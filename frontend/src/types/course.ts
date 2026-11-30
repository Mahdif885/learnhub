/** Mirrors the backend DTOs in com.learnhub.dto.course. */

export type CourseLevel = 'BEGINNER' | 'INTERMEDIATE' | 'ADVANCED';
export type CourseStatus = 'DRAFT' | 'PUBLISHED' | 'ARCHIVED';
export type LessonType = 'VIDEO' | 'DOCUMENT' | 'TEXT';
export type EnrollmentStatus = 'ACTIVE' | 'COMPLETED';

export interface Category {
  id: number;
  name: string;
  slug: string;
}

export interface Trainer {
  id: number;
  firstName: string;
  lastName: string;
  bio: string | null;
}

export interface CourseSummary {
  id: number;
  title: string;
  slug: string;
  shortDescription: string | null;
  level: CourseLevel;
  status: CourseStatus;
  language: string;
  estimatedDurationMinutes: number | null;
  category: Category | null;
  trainer: Trainer;
  /** Relative to the API base, e.g. /media/12/content */
  thumbnailUrl: string | null;
  moduleCount: number;
  lessonCount: number;
  totalDurationSeconds: number;
  enrollmentCount: number;
  publishedAt: string | null;
  updatedAt: string;
  /** Average rating out of 5, null before the first review */
  ratingAverage: number | null;
  ratingCount: number;
  /** Price in cents, null for a free course */
  priceCents: number | null;
}

export interface LessonSummary {
  id: number;
  title: string;
  type: LessonType;
  position: number;
  durationSeconds: number | null;
  preview: boolean;
  hasMedia: boolean;
}

export interface QuizSummary {
  id: number;
  title: string;
  questionCount: number;
  passingScore: number;
}

export interface CourseModule {
  id: number;
  title: string;
  description: string | null;
  position: number;
  lessons: LessonSummary[];
  quizzes: QuizSummary[];
}

export interface LessonProgress {
  lessonId: number;
  completed: boolean;
  lastPositionSeconds: number;
  timeSpentSeconds: number;
}

/** Items are lessons (completed) and quizzes (passed). */
export interface CourseProgress {
  percent: number;
  status: EnrollmentStatus;
  completedItems: number;
  totalItems: number;
  completedLessonIds: number[];
  passedQuizIds: number[];
  resumeLessonId: number | null;
  completedAt: string | null;
}

export interface CourseDetail {
  summary: CourseSummary;
  description: string | null;
  thumbnailId: number | null;
  modules: CourseModule[];
  enrolled: boolean;
  canEdit: boolean;
  /** Present when the viewer is enrolled. */
  progress: CourseProgress | null;
  /** What the learner will be able to do */
  objectives: string[];
  skills: string[];
  /** Published courses of the trainer and distinct learners enrolled in them */
  trainerStats: { courses: number; learners: number };
  /** Price and access of the viewer; null in the course editor */
  offer: CourseOffer | null;
}

export interface CourseOffer {
  paid: boolean;
  priceCents: number | null;
  purchased: boolean;
  /** The viewer has Premium right now */
  premium: boolean;
  /** The viewer may open the lessons */
  canLearn: boolean;
}

export interface MediaFile {
  id: number;
  originalName: string;
  contentType: string;
  size: number;
  contentUrl: string;
  createdAt: string;
}

export interface Lesson {
  id: number;
  title: string;
  type: LessonType;
  content: string | null;
  durationSeconds: number | null;
  preview: boolean;
  position: number;
  moduleId: number;
  courseId: number;
  courseSlug: string;
  media: MediaFile | null;
  /** Present when the viewer is enrolled. */
  progress: LessonProgress | null;
}

export interface Enrollment {
  id: number;
  course: CourseSummary;
  status: EnrollmentStatus;
  progressPercent: number;
  enrolledAt: string;
  lastAccessedAt: string | null;
  completedAt: string | null;
  resumeLessonId: number | null;
}

export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface CoursePayload {
  title: string;
  shortDescription: string | null;
  description: string | null;
  level: CourseLevel;
  language: string;
  categoryId: number | null;
  estimatedDurationMinutes: number | null;
  thumbnailId: number | null;
  objectives?: string[];
  skills?: string[];
  /** 0 for free */
  priceCents?: number;
}

export interface LessonPayload {
  title: string;
  type: LessonType;
  content: string | null;
  durationSeconds: number | null;
  preview: boolean;
  mediaId: number | null;
}

export interface PublicStats {
  publishedCourses: number;
  learners: number;
  trainers: number;
  certificates: number;
}

export interface Review {
  id: number;
  /** First name and initial */
  authorName: string;
  rating: number;
  comment: string | null;
  createdAt: string;
  updatedAt: string;
  mine: boolean;
}

export interface ReviewList {
  average: number | null;
  count: number;
  /** Reviews per rating: index 0 for 1 star, index 4 for 5 stars */
  distribution: number[];
  items: Review[];
  mine: Review | null;
  canReview: boolean;
  /** Why the signed-in user cannot review yet */
  reason: string | null;
}

export type ReadinessKey =
  | 'HAS_LESSON'
  | 'MEDIA_COMPLETE'
  | 'SHORT_DESCRIPTION'
  | 'DESCRIPTION'
  | 'COVER'
  | 'CATEGORY'
  | 'OBJECTIVES'
  | 'QUIZ'
  | 'PREVIEW';

/** "Prêt à publier ?": what a draft course has and what it still lacks. */
export interface CourseReadiness {
  /** Every required point is done */
  canPublish: boolean;
  done: number;
  total: number;
  items: { key: ReadinessKey; required: boolean; done: boolean }[];
}

/** Plan of a course proposed by the AI, reviewed by the trainer, then turned into a draft. */
export interface CourseOutline {
  title: string;
  shortDescription: string | null;
  description: string | null;
  level: CourseLevel;
  objectives: string[];
  skills: string[];
  modules: { title: string; description: string | null; lessons: { title: string; summary: string | null }[] }[];
  /** The model that wrote the plan */
  model: string | null;
}

export interface CourseOutlineRequest {
  topic: string;
  audience: string | null;
  level: CourseLevel;
  modules: number;
}

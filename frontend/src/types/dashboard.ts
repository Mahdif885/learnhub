import type { Role } from './index';
import type { Certificate } from './certificate';
import type { CourseStatus, Enrollment, EnrollmentStatus } from './course';
import type { LiveClass } from './extras';

export interface WeekCount {
  /** Monday of the week, YYYY-MM-DD */
  weekStart: string;
  count: number;
}

export interface LearnerDashboard {
  resume: Enrollment | null;
  stats: {
    activeCourses: number;
    completedCourses: number;
    certificates: number;
    lessonsCompleted: number;
    timeSpentSeconds: number;
    averageQuizScore: number | null;
  };
  inProgress: Enrollment[];
  recentAttempts: {
    quizId: number;
    quizTitle: string;
    courseTitle: string;
    courseSlug: string;
    percentage: number | null;
    passed: boolean | null;
    submittedAt: string | null;
  }[];
  certificates: Certificate[];
}

export interface CourseStats {
  id: number;
  title: string;
  slug: string;
  status: CourseStatus;
  enrollments: number;
  activeLast7Days: number;
  averageProgress: number | null;
  completionRate: number | null;
  quizPassRate: number | null;
  averageQuizScore: number | null;
}

export interface TrainerDashboard {
  totals: {
    courses: number;
    publishedCourses: number;
    learners: number;
    enrollments: number;
    completions: number;
    averageProgress: number | null;
    quizPassRate: number | null;
    /** Paid purchases of these courses and their total, in cents */
    sales: number;
    revenueCents: number;
  };
  courses: CourseStats[];
  inactiveLearners: {
    learnerName: string;
    learnerEmail: string;
    courseId: number;
    courseTitle: string;
    courseSlug: string;
    progressPercent: number;
    lastAccessedAt: string | null;
  }[];
  enrollmentsPerWeek: WeekCount[];
  /** Virtual classes to come in these courses, soonest first */
  upcomingClasses: LiveClass[];
}

export interface CourseLearner {
  learnerId: number;
  name: string;
  email: string;
  enrolledAt: string;
  lastAccessedAt: string | null;
  status: EnrollmentStatus;
  progressPercent: number;
  completedLessons: number;
  totalLessons: number;
  passedQuizzes: number;
  totalQuizzes: number;
  timeSpentSeconds: number;
  averageQuizScore: number | null;
  certificateCode: string | null;
}

export interface AdminStats {
  learners: number;
  trainers: number;
  admins: number;
  disabledUsers: number;
  publishedCourses: number;
  draftCourses: number;
  enrollments: number;
  completions: number;
  certificates: number;
  quizAttempts: number;
  signupsPerWeek: WeekCount[];
  enrollmentsPerWeek: WeekCount[];
  /** All paid purchases, in cents */
  revenueCents: number;
  premiumSubscribers: number;
}

export interface AdminUser {
  id: number;
  email: string;
  firstName: string;
  lastName: string;
  role: Role;
  enabled: boolean;
  createdAt: string;
}

/** Drop-off statistics of a course, step by step in course order. */
export interface CourseFunnel {
  courseId: number;
  courseTitle: string;
  enrolled: number;
  finished: number;
  inactive: number;
  inactiveAfterDays: number;
  steps: FunnelStep[];
}

export interface FunnelStep {
  kind: 'LESSON' | 'QUIZ';
  id: number;
  title: string;
  moduleTitle: string;
  reached: number;
  completed: number;
  averageSeconds: number | null;
  stoppedHere: number;
}

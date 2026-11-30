import type { CourseSummary, Review } from './course';

export interface TrainerProfile {
  id: number;
  firstName: string;
  lastName: string;
  bio: string | null;
  memberSince: string;
  courseCount: number;
  learners: number;
  ratingAverage: number | null;
  ratingCount: number;
  skills: string[];
  courses: CourseSummary[];
  reviews: { review: Review; courseTitle: string; courseSlug: string }[];
}

export interface Announcement {
  id: number;
  title: string;
  body: string;
  authorName: string;
  createdAt: string;
  /** Learners notified: only for course editors */
  recipients: number | null;
  emailed: boolean;
}

export interface AnnouncementList {
  items: Announcement[];
  canPost: boolean;
}

export interface AdminReview {
  id: number;
  rating: number;
  comment: string | null;
  authorName: string;
  authorEmail: string;
  courseId: number;
  courseTitle: string;
  courseSlug: string;
  updatedAt: string;
}

/** A virtual class: a video meeting scheduled by the trainer for the learners of a course. */
export interface LiveClass {
  id: number;
  courseId: number;
  courseTitle: string;
  courseSlug: string;
  title: string;
  description: string | null;
  hostName: string;
  startsAt: string;
  durationMinutes: number;
  /** When the room opens for learners: 15 minutes before the start */
  joinableAt: string;
  /** Null for a learner while the room is closed */
  joinUrl: string | null;
  ended: boolean;
}

export interface LiveClassList {
  upcoming: LiveClass[];
  past: LiveClass[];
  canSchedule: boolean;
}

export interface LiveClassPayload {
  title: string;
  description: string | null;
  /** ISO instant */
  startsAt: string;
  durationMinutes: number;
}

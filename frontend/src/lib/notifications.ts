import type { NotificationMessage } from '../types';

/** Where a notification leads, from the ids it carries; null when it has nowhere to go. */
export function notificationLink(item: NotificationMessage): string | null {
  const d = item.data ?? {};
  const slug = typeof d.courseSlug === 'string' ? d.courseSlug : null;
  if (slug && d.lessonId != null && d.questionId != null) return `/learn/${slug}/${d.lessonId}#question-${d.questionId}`;
  if (slug && d.lessonId != null) return `/learn/${slug}/${d.lessonId}`;
  if (slug && item.type === 'COURSE_ANNOUNCEMENT') return `/catalog/${slug}#annonces`;
  if (slug && item.type === 'REVIEW_REMOVED') return `/catalog/${slug}#avis`;
  // The date and the button to join are on the learner's home page
  if (item.type === 'LIVE_CLASS_SCHEDULED') return '/';
  if (item.type === 'CERTIFICATE_ISSUED') return '/certificates';
  if (item.type === 'PREMIUM_STARTED') return '/premium';
  if (slug) return `/catalog/${slug}`;
  return null;
}

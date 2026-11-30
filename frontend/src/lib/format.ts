import i18n, { currentLocale } from '../i18n';
import type { CourseLevel, CourseStatus, LessonType } from '../types/course';

export const LEVEL_LABELS: Record<CourseLevel, string> = {
  get BEGINNER() {
    return i18n.t('Débutant');
  },
  get INTERMEDIATE() {
    return i18n.t('Intermédiaire');
  },
  get ADVANCED() {
    return i18n.t('Avancé');
  },
};

export const STATUS_LABELS: Record<CourseStatus, string> = {
  get DRAFT() {
    return i18n.t('Brouillon');
  },
  get PUBLISHED() {
    return i18n.t('Publié');
  },
  get ARCHIVED() {
    return i18n.t('Archivé');
  },
};

export const LESSON_TYPE_LABELS: Record<LessonType, string> = {
  get VIDEO() {
    return i18n.t('Vidéo');
  },
  get DOCUMENT() {
    return i18n.t('Document');
  },
  get TEXT() {
    return i18n.t('Texte');
  },
};

export const LANGUAGE_LABELS: Record<string, string> = {
  get fr() {
    return i18n.t('Français');
  },
  get en() {
    return i18n.t('Anglais');
  },
  get ar() {
    return i18n.t('Arabe');
  },
};

/** 5400 -> "1 h 30", 720 -> "12 min", 40 -> "1 min". */
export function formatDuration(seconds: number | null | undefined): string {
  if (!seconds || seconds <= 0) return '';
  const minutes = Math.max(1, Math.round(seconds / 60));
  if (minutes < 60) return `${minutes} min`;
  const hours = Math.floor(minutes / 60);
  const rest = minutes % 60;
  return rest === 0 ? `${hours} h` : `${hours} h ${String(rest).padStart(2, '0')}`;
}

export function formatFileSize(bytes: number): string {
  if (bytes < 1024 * 1024) return `${Math.max(1, Math.round(bytes / 1024))} Ko`;
  if (bytes < 1024 * 1024 * 1024) return `${(bytes / (1024 * 1024)).toFixed(1).replace('.', ',')} Mo`;
  return `${(bytes / (1024 * 1024 * 1024)).toFixed(2).replace('.', ',')} Go`;
}

export function formatDate(iso: string | null | undefined): string {
  if (!iso) return '';
  return new Date(iso).toLocaleDateString(currentLocale(), { day: 'numeric', month: 'long', year: 'numeric' });
}

export function plural(count: number, singular: string, pluralForm = `${singular}s`): string {
  return `${count} ${count > 1 ? pluralForm : singular}`;
}

/** Course duration shown to learners: real lesson total when known, else the trainer's estimate. */
export function courseDuration(totalSeconds: number, estimatedMinutes: number | null): string {
  return formatDuration(totalSeconds) || formatDuration((estimatedMinutes ?? 0) * 60);
}

export const QUESTION_TYPE_LABELS: Record<'SINGLE_CHOICE' | 'MULTIPLE_CHOICE' | 'TRUE_FALSE', string> = {
  get SINGLE_CHOICE() {
    return i18n.t('Choix unique');
  },
  get MULTIPLE_CHOICE() {
    return i18n.t('Choix multiple');
  },
  get TRUE_FALSE() {
    return i18n.t('Vrai ou faux');
  },
};

/** 66.7 -> "66,7 %", 100 -> "100 %". */
export function formatPercent(value: number | null | undefined): string {
  if (value === null || value === undefined) return '';
  return `${String(Math.round(value * 10) / 10).replace('.', ',')} %`;
}

/** 1.5 -> "1,5". */
export function formatPoints(value: number): string {
  return String(Math.round(value * 10) / 10).replace('.', ',');
}

/** 125 -> "2:05". */
export function formatClock(totalSeconds: number): string {
  const s = Math.max(0, Math.floor(totalSeconds));
  const hours = Math.floor(s / 3600);
  const minutes = Math.floor((s % 3600) / 60);
  const seconds = String(s % 60).padStart(2, '0');
  return hours > 0 ? `${hours}:${String(minutes).padStart(2, '0')}:${seconds}` : `${minutes}:${seconds}`;
}

export function formatDateTime(iso: string | null | undefined): string {
  if (!iso) return '';
  return new Date(iso).toLocaleString(currentLocale(), { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' });
}

/** "19,00 €" from cents and an ISO currency code. */
export function formatPrice(cents: number, currency = 'eur'): string {
  return new Intl.NumberFormat(currentLocale(), { style: 'currency', currency: currency.toUpperCase() }).format(cents / 100);
}

/** "à l'instant", "il y a 5 minutes", "hier", then the date after a week. */
export function formatRelative(iso: string, now = Date.now()): string {
  const seconds = Math.round((new Date(iso).getTime() - now) / 1000);
  const abs = Math.abs(seconds);
  const relative = new Intl.RelativeTimeFormat(currentLocale(), { numeric: 'auto' });
  if (abs < 45) return i18n.t("à l'instant");
  if (abs < 3600) return relative.format(Math.round(seconds / 60), 'minute');
  if (abs < 86400) return relative.format(Math.round(seconds / 3600), 'hour');
  if (abs < 7 * 86400) return relative.format(Math.round(seconds / 86400), 'day');
  return formatDate(iso);
}

/** "jeudi 3 décembre à 18:00": a date and time to come, with the day of the week. */
export function formatAppointment(iso: string): string {
  return new Date(iso).toLocaleString(currentLocale(), { weekday: 'long', day: 'numeric', month: 'long', hour: '2-digit', minute: '2-digit' });
}

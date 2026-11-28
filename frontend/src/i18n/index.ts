import i18n from 'i18next';
import { initReactI18next } from 'react-i18next';
import { ar } from './ar';
import { en } from './en';
import { fr } from './fr';

/**
 * Interface languages. The keys are the French texts themselves: French needs no dictionary (only plural forms),
 * and a text not yet translated simply stays in French. Course content written by trainers is not translated.
 */
export const LANGUAGES = [
  { code: 'fr', label: 'Français', dir: 'ltr', locale: 'fr-FR' },
  { code: 'en', label: 'English', dir: 'ltr', locale: 'en-GB' },
  { code: 'ar', label: 'العربية', dir: 'rtl', locale: 'ar-TN' },
] as const;

export type LanguageCode = (typeof LANGUAGES)[number]['code'];
const STORAGE_KEY = 'learnhub-lang';

function initialLanguage(): LanguageCode {
  try {
    const saved = localStorage.getItem(STORAGE_KEY);
    if (saved && LANGUAGES.some((l) => l.code === saved)) return saved as LanguageCode;
  } catch {
    /* storage blocked: fall through */
  }
  return 'fr';
}

void i18n.use(initReactI18next).init({
  resources: { fr: { translation: fr }, en: { translation: en }, ar: { translation: ar } },
  lng: initialLanguage(),
  fallbackLng: false,
  keySeparator: false,
  nsSeparator: false,
  returnEmptyString: false,
  interpolation: { escapeValue: false },
});

export function setLanguage(code: LanguageCode) {
  try {
    localStorage.setItem(STORAGE_KEY, code);
  } catch {
    /* remembered for this visit only */
  }
  void i18n.changeLanguage(code);
}

export function languageInfo(code: string = i18n.language) {
  return LANGUAGES.find((l) => l.code === code) ?? LANGUAGES[0];
}

/** Locale for dates and numbers in the current language. */
export function currentLocale(): string {
  return languageInfo().locale;
}

export default i18n;

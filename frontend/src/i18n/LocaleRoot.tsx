import createCache from '@emotion/cache';
import { CacheProvider } from '@emotion/react';
import { GlobalStyles, ThemeProvider } from '@mui/material';
import { Fragment, useEffect, useMemo, type ReactNode } from 'react';
import { useTranslation } from 'react-i18next';
import { prefixer } from 'stylis';
import rtlPlugin from 'stylis-plugin-rtl';
import { makeTheme } from '../theme/theme';
import { languageInfo } from './index';

const ltrCache = createCache({ key: 'mui' });
// In Arabic every style is mirrored (margin-left becomes margin-right…), so the whole layout reads right to left
const rtlCache = createCache({ key: 'muirtl', stylisPlugins: [prefixer, rtlPlugin] });

const DIRECTIONAL = ['ArrowBack', 'ArrowForward', 'ChevronLeft', 'ChevronRight', 'KeyboardArrowLeft', 'KeyboardArrowRight',
  'NavigateBefore', 'NavigateNext', 'ArrowBackIos', 'ArrowForwardIos', 'LastPage', 'FirstPage'];
const RTL_ICONS = {
  [DIRECTIONAL.map((name) => `[dir="rtl"] [data-testid="${name}Icon"]`).join(', ')]: { transform: 'scaleX(-1)' },
  // Course content stays in French inside the Arabic interface: each paragraph takes the direction of its own
  // first letter, so "Pourquoi ?" keeps its question mark at the end
  '[dir="rtl"] .MuiTypography-root, [dir="rtl"] .MuiButton-root, [dir="rtl"] .MuiChip-label, [dir="rtl"] .MuiAlert-message': {
    unicodeBidi: 'plaintext',
  },
};

/** Theme and direction of the current language; sets <html lang dir> for screen readers and the browser. */
export function LocaleRoot({ children }: { children: ReactNode }) {
  const { i18n } = useTranslation();
  const info = languageInfo(i18n.language);
  const theme = useMemo(() => makeTheme(info.dir), [info.dir]);

  useEffect(() => {
    document.documentElement.lang = info.code;
    document.documentElement.dir = info.dir;
  }, [info]);

  return (
    <CacheProvider value={info.dir === 'rtl' ? rtlCache : ltrCache}>
      {/* Light by default; the toggle in the top bar switches, and the choice is remembered (new key: older visits stored "system") */}
      <ThemeProvider theme={theme} defaultMode="light" modeStorageKey="learnhub-mode">
        {/* Arrows point the way of reading: mirrored in Arabic (MUI icons carry their name in data-testid) */}
        <GlobalStyles styles={RTL_ICONS} />
        {/* Remounting on a language change re-renders every text (the query cache lives outside and is kept) */}
        <Fragment key={info.code}>{children}</Fragment>
      </ThemeProvider>
    </CacheProvider>
  );
}

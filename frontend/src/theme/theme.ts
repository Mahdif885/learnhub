import { createTheme } from '@mui/material/styles';
import '@fontsource/bricolage-grotesque/500.css';
import '@fontsource/bricolage-grotesque/700.css';
import '@fontsource/source-sans-3/400.css';
import '@fontsource/source-sans-3/600.css';
import '@fontsource/noto-sans-arabic/400.css';
import '@fontsource/noto-sans-arabic/600.css';
import '@fontsource/noto-sans-arabic/700.css';

/**
 * LearnHub design tokens.
 * Forest ink for structure, a calm green for actions, saffron reserved for progress and achievement
 * (progress bars, completed steps, certificates) so it always means "you advanced".
 */
export const tokens = {
  ink: '#17322B',
  green: '#1E6B52',
  greenLight: '#5FBF98',
  saffron: '#E8B23A',
  paper: '#F4F7F6',
  line: '#DCE3E0',
  text: '#1B2420',
  muted: '#55645E',
};

// Arabic letters are not in the Latin fonts: the browser takes them from Noto Sans Arabic
const headingFont = '"Bricolage Grotesque", "Noto Sans Arabic", "Segoe UI", sans-serif';
const bodyFont = '"Source Sans 3", "Noto Sans Arabic", "Segoe UI", system-ui, sans-serif';

/** The theme for one writing direction: the Arabic interface uses 'rtl'. */
export const makeTheme = (direction: 'ltr' | 'rtl' = 'ltr') =>
  createTheme({
  direction,
  cssVariables: { colorSchemeSelector: 'class' },
  colorSchemes: {
    light: {
      palette: {
        primary: { main: tokens.green, dark: tokens.ink, contrastText: '#FFFFFF' },
        secondary: { main: tokens.saffron, contrastText: tokens.ink },
        background: { default: tokens.paper, paper: '#FFFFFF' },
        text: { primary: tokens.text, secondary: tokens.muted },
        divider: tokens.line,
      },
    },
    dark: {
      palette: {
        primary: { main: tokens.greenLight, dark: '#3E9C78', contrastText: '#0D1A16' },
        secondary: { main: tokens.saffron, contrastText: '#0D1A16' },
        // Lighter red: delete buttons stay readable (4.5:1) on dark cards
        error: { main: '#FF7A70', contrastText: '#0D1A16' },
        background: { default: '#0F1A17', paper: '#16241F' },
        text: { primary: '#E4EDE9', secondary: '#9DB0A8' },
        divider: '#26372F',
      },
    },
  },
  shape: { borderRadius: 8 },
  typography: {
    fontFamily: bodyFont,
    fontSize: 15,
    h1: { fontFamily: headingFont, fontWeight: 700, fontSize: '2.6rem', lineHeight: 1.1, letterSpacing: '-0.02em' },
    h2: { fontFamily: headingFont, fontWeight: 700, fontSize: '2rem', lineHeight: 1.15, letterSpacing: '-0.015em' },
    h3: { fontFamily: headingFont, fontWeight: 700, fontSize: '1.5rem', lineHeight: 1.2 },
    h4: { fontFamily: headingFont, fontWeight: 500, fontSize: '1.25rem', lineHeight: 1.3 },
    h5: { fontFamily: headingFont, fontWeight: 500, fontSize: '1.1rem' },
    h6: { fontFamily: headingFont, fontWeight: 500, fontSize: '1rem' },
    body1: { lineHeight: 1.6 },
    button: { textTransform: 'none', fontWeight: 600, letterSpacing: 0 },
  },
  components: {
    // A clearly visible focus ring for keyboard users, on every focusable element
    MuiCssBaseline: {
      styleOverrides: {
        // !important: MUI components reset their own outline, which would otherwise win
        '*:focus-visible:not(main)': {
          outline: '3px solid var(--mui-palette-primary-main) !important',
          outlineOffset: '2px',
        },
      },
    },
    MuiButton: {
      defaultProps: { disableElevation: true },
      styleOverrides: { root: { borderRadius: 8, paddingInline: 18 } },
    },
    MuiPaper: {
      defaultProps: { elevation: 0 },
      styleOverrides: { outlined: { borderRadius: 14 } },
    },
    MuiTextField: { defaultProps: { fullWidth: true } },
    MuiLinearProgress: {
      styleOverrides: {
        root: { height: 8, borderRadius: 4 },
        bar: { borderRadius: 4 },
      },
    },
  },
});

export const theme = makeTheme();

import { useTranslation } from 'react-i18next';
import CheckCircle from '@mui/icons-material/CheckCircle';
import { Box, Stack, Typography } from '@mui/material';
import { CHOICE_LETTERS, type LiveChoice } from '../../api/live';
import { visuallyHidden } from '../../lib/a11y';

/**
 * The class's answers to a question: one bar per choice, the right ones marked. Used on the projector and on phones.
 * {@code mine} outlines what this participant chose.
 */
export function LiveChoiceBars({ choices, large = false, mine = [] }: { choices: LiveChoice[]; large?: boolean; mine?: number[] }) {
  const { t } = useTranslation();
  const total = choices.reduce((sum, c) => sum + (c.count ?? 0), 0);
  return (
    <Stack component="ul" spacing={large ? 1.5 : 1} sx={{ listStyle: 'none', p: 0, m: 0 }}>
      {choices.map((choice, i) => {
        const count = choice.count ?? 0;
        const share = total === 0 ? 0 : Math.round((count / total) * 100);
        const right = choice.correct === true;
        return (
          <Box
            component="li"
            key={choice.id}
            sx={{
              position: 'relative',
              borderRadius: 2,
              overflow: 'hidden',
              border: 2,
              borderColor: right ? 'success.main' : mine.includes(choice.id) ? 'text.secondary' : 'divider',
              bgcolor: 'background.paper',
            }}
          >
            <Box
              aria-hidden
              sx={{
                position: 'absolute',
                inset: 0,
                width: `${share}%`,
                bgcolor: right ? 'success.main' : 'action.selected',
                opacity: right ? 0.22 : 1,
                transition: 'width 0.6s ease',
                '@media (prefers-reduced-motion: reduce)': { transition: 'none' },
              }}
            />
            <Stack direction="row" spacing={1.5} sx={{ position: 'relative', alignItems: 'center', px: 2, py: large ? 1.75 : 1.25 }}>
              <Typography sx={{ fontWeight: 700, width: '1.5em', fontSize: large ? '1.4rem' : '1rem' }}>{CHOICE_LETTERS[i]}</Typography>
              <Typography sx={{ flex: 1, fontSize: large ? '1.4rem' : '1rem', fontWeight: right ? 700 : 400, overflowWrap: 'anywhere' }}>
                {choice.text}
                {right && (
                  <>
                    <CheckCircle color="success" sx={{ ml: 1, verticalAlign: 'middle', fontSize: large ? '1.6rem' : '1.2rem' }} aria-hidden />
                    <Box component="span" sx={visuallyHidden}>
                      (bonne réponse)
                    </Box>
                  </>
                )}
                {mine.includes(choice.id) && (
                  <Typography component="span" variant="body2" color="text.secondary" sx={{ ml: 1 }}>
                    {t("votre choix")}
                  </Typography>
                )}
              </Typography>
              <Typography sx={{ fontWeight: 700, fontSize: large ? '1.4rem' : '1rem', whiteSpace: 'nowrap' }}>
                {count} <Box component="span" sx={{ fontWeight: 400, color: 'text.secondary', fontSize: '0.8em' }}>({share} %)</Box>
              </Typography>
            </Stack>
          </Box>
        );
      })}
    </Stack>
  );
}

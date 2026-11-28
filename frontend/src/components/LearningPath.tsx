import { useTranslation } from 'react-i18next';
import { Box, Typography } from '@mui/material';
import { tokens } from '../theme/theme';

const STEPS = [
  { title: 'Les fondamentaux', detail: '3 leçons, quiz réussi à 92 %', state: 'done' },
  { title: 'État et hooks', detail: '2 leçons sur 3', state: 'current' },
  { title: 'Formulaires', detail: '4 leçons', state: 'todo' },
  { title: 'Certificat', detail: 'Délivré à la fin du parcours', state: 'goal' },
] as const;

/**
 * The signature visual of the sign-in screens: a course seen as a path,
 * with the saffron line showing how far the learner has come.
 */
export function LearningPath() {
  const { t } = useTranslation();
  return (
    <Box component="ol" sx={{ listStyle: 'none', m: 0, p: 0, position: 'relative' }} aria-label={t("Exemple de parcours")}>
      {STEPS.map((step, index) => {
        const reached = step.state === 'done' || step.state === 'current';
        const isLast = index === STEPS.length - 1;
        return (
          <Box component="li" key={step.title} sx={{ display: 'grid', gridTemplateColumns: '28px 1fr', columnGap: 2 }}>
            <Box sx={{ display: 'flex', flexDirection: 'column', alignItems: 'center' }}>
              <Box
                sx={{
                  width: step.state === 'goal' ? 22 : 16,
                  height: step.state === 'goal' ? 22 : 16,
                  mt: 0.5,
                  borderRadius: step.state === 'goal' ? '6px' : '50%',
                  bgcolor: step.state === 'done' ? tokens.saffron : 'transparent',
                  border: `2px solid ${reached ? tokens.saffron : 'rgba(244,247,246,0.35)'}`,
                  boxShadow: step.state === 'current' ? `0 0 0 6px rgba(232,178,58,0.18)` : 'none',
                }}
              />
              {!isLast && (
                <Box
                  sx={{
                    flex: 1,
                    width: 2,
                    my: 0.75,
                    minHeight: 44,
                    background:
                      step.state === 'done'
                        ? tokens.saffron
                        : step.state === 'current'
                          ? `linear-gradient(${tokens.saffron} 0 55%, rgba(244,247,246,0.25) 55% 100%)`
                          : 'rgba(244,247,246,0.25)',
                  }}
                />
              )}
            </Box>
            <Box sx={{ pb: isLast ? 0 : 2.5 }}>
              <Typography sx={{ color: '#F4F7F6', fontWeight: 600, fontSize: '1.05rem' }}>{t(step.title)}</Typography>
              <Typography sx={{ color: 'rgba(244,247,246,0.65)', fontSize: '0.92rem' }}>{t(step.detail)}</Typography>
            </Box>
          </Box>
        );
      })}
    </Box>
  );
}

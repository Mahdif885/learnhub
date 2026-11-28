import { useTranslation } from 'react-i18next';
import { Box, Typography } from '@mui/material';
import { useState } from 'react';
import { useSubscription } from '../../realtime/RealtimeProvider';

/**
 * "2 autres personnes suivent cette leçon en ce moment": live count from the server (the viewer included),
 * shown only when someone else is there. Nothing about who: just the number.
 */
export function LessonPresence({ lessonId }: { lessonId: number }) {
  const { t } = useTranslation();
  const [count, setCount] = useState<{ lessonId: number; count: number } | null>(null);
  useSubscription<{ lessonId: number; count: number }>(`/topic/lessons/${lessonId}/presence`, (event) => setCount(event));
  const others = count && count.lessonId === lessonId ? count.count - 1 : 0;
  if (others <= 0) return null;
  return (
    <Box
      role="status"
      data-testid="lesson-presence"
      sx={{ display: 'inline-flex', alignItems: 'center', gap: 1, px: 1.5, py: 0.5, borderRadius: 999, bgcolor: 'action.hover' }}
    >
      <Box
        aria-hidden
        sx={{
          width: 8,
          height: 8,
          borderRadius: '50%',
          bgcolor: 'success.main',
          animation: 'presencePulse 2s ease-in-out infinite',
          '@keyframes presencePulse': { '0%, 100%': { opacity: 1 }, '50%': { opacity: 0.35 } },
          '@media (prefers-reduced-motion: reduce)': { animation: 'none' },
        }}
      />
      <Typography variant="body2">
        {t('{{count}} autre personne suit cette leçon en ce moment', { count: others })}
      </Typography>
    </Box>
  );
}

import EventOutlined from '@mui/icons-material/EventOutlined';
import { Box, Paper, Stack, Typography } from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { liveClassApi } from '../../api/extras';
import { formatAppointment, formatDuration } from '../../lib/format';
import { useSubscription } from '../../realtime/RealtimeProvider';
import type { NotificationMessage } from '../../types';
import { LiveClassJoinButton } from './LiveClassJoinButton';

/**
 * Learner home page: the virtual classes to come in the courses they follow. Nothing is shown when there is none.
 * A class scheduled while the page is open appears at once (notification over WebSocket).
 */
export function UpcomingLiveClasses() {
  const { t } = useTranslation();
  const classes = useQuery({ queryKey: ['my-live-classes'], queryFn: liveClassApi.mine, refetchInterval: 60_000 });
  useSubscription<NotificationMessage>('/user/queue/notifications', (message) => {
    if (message.type === 'LIVE_CLASS_SCHEDULED') void classes.refetch();
  });
  if (!classes.data || classes.data.length === 0) return null;

  return (
    <Paper variant="outlined" component="section" aria-labelledby="upcoming-live-classes" sx={{ p: { xs: 2, sm: 2.5 }, mb: 3 }} data-testid="upcoming-live-classes">
      <Stack direction="row" spacing={1.25} sx={{ alignItems: 'center', mb: 1.5 }}>
        <EventOutlined sx={{ color: 'primary.main' }} aria-hidden />
        <Typography variant="h5" component="h2" id="upcoming-live-classes">
          {t('Classes virtuelles à venir')}
        </Typography>
      </Stack>
      <Stack component="ul" spacing={2} sx={{ listStyle: 'none', m: 0, p: 0 }}>
        {classes.data.map((c) => (
          <Box component="li" key={c.id} sx={{ minWidth: 0 }}>
            <Typography sx={{ fontWeight: 600, overflowWrap: 'anywhere' }}>{c.title}</Typography>
            <Typography variant="body2" color="text.secondary" sx={{ overflowWrap: 'anywhere' }}>
              {c.courseTitle} · {formatAppointment(c.startsAt)} · {formatDuration(c.durationMinutes * 60)} ·{' '}
              {t('avec {{name}}', { name: c.hostName })}
            </Typography>
            <Stack direction="row" spacing={1.5} sx={{ mt: 1, alignItems: 'center', flexWrap: 'wrap', rowGap: 0.5 }}>
              <LiveClassJoinButton liveClass={c} onOpen={() => void classes.refetch()} />
            </Stack>
          </Box>
        ))}
      </Stack>
    </Paper>
  );
}

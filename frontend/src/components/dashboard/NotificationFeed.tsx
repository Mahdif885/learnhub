import { useTranslation } from 'react-i18next';
import { visuallyHidden } from '../../lib/a11y';
import { Box, Paper, Stack, Typography } from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import { notificationApi } from '../../api/dashboard';
import { formatDateTime } from '../../lib/format';
import { tokens } from '../../theme/theme';

/**
 * Saved notifications, newest first. New ones arrive live: the app layout refreshes this list
 * whenever the server pushes a notification.
 */
export function NotificationFeed({ title = 'Activité récente', limit = 8 }: { title?: string; limit?: number }) {
  const { t } = useTranslation();
  const notifications = useQuery({ queryKey: ['notifications'], queryFn: () => notificationApi.list(30) });
  const items = notifications.data?.items.slice(0, limit) ?? [];

  return (
    <Paper variant="outlined" sx={{ p: { xs: 2, sm: 2.5 } }}>
      <Typography variant="h5" component="h2" sx={{ mb: 2 }}>
        {t(title)}
      </Typography>
      {notifications.isSuccess && items.length === 0 && (
        <Typography color="text.secondary" data-testid="feed-empty">
          {t("Rien pour le moment. Les inscriptions, quiz corrigés, cours terminés et certificats apparaîtront ici.")}
        </Typography>
      )}
      <Stack component="ol" spacing={1.75} sx={{ listStyle: 'none', m: 0, p: 0 }} data-testid="feed">
        {items.map((item) => (
          <Box component="li" key={item.id ?? item.timestamp} sx={{ display: 'grid', gridTemplateColumns: '10px 1fr', columnGap: 1.25 }}>
            <Box
              aria-hidden
              sx={{ width: 8, height: 8, mt: 0.9, borderRadius: '50%', bgcolor: item.read ? 'divider' : tokens.saffron }}
            />
            <Box sx={{ minWidth: 0 }}>
              <Typography sx={{ fontWeight: 600 }}>
                {!item.read && <Box component="span" sx={visuallyHidden}>{t("Non lue :")} </Box>}
                {item.title}
              </Typography>
              <Typography color="text.secondary">{item.message}</Typography>
              <Typography variant="body2" color="text.secondary">
                {formatDateTime(item.timestamp)}
              </Typography>
            </Box>
          </Box>
        ))}
      </Stack>
    </Paper>
  );
}

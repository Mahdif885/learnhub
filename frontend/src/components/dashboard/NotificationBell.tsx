import { useTranslation } from 'react-i18next';
import NotificationsOutlined from '@mui/icons-material/NotificationsOutlined';
import { Badge, Box, Divider, IconButton, Menu, MenuItem, Typography } from '@mui/material';
import { useNavigate } from 'react-router-dom';
import { notificationLink } from '../../lib/notifications';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { notificationApi } from '../../api/dashboard';
import { formatDateTime } from '../../lib/format';
import { useSubscription } from '../../realtime/RealtimeProvider';
import type { NotificationMessage } from '../../types';

/** Queries that a pushed notification can make stale. */
const REFRESHED_BY_NOTIFICATIONS = [
  'notifications',
  'learner-dashboard',
  'trainer-dashboard',
  'admin-stats',
  'enrollments',
  'certificates',
  'questions-inbox',
];

/**
 * Bell in the top bar: unread count, latest notifications; opening it marks them read.
 * It also owns the live subscription, so every page stays up to date.
 */
export function NotificationBell() {
  const { t } = useTranslation();
  const queryClient = useQueryClient();
  const [anchor, setAnchor] = useState<HTMLElement | null>(null);
  const navigate = useNavigate();
  const notifications = useQuery({ queryKey: ['notifications'], queryFn: () => notificationApi.list(30) });

  useSubscription<NotificationMessage>('/user/queue/notifications', () => {
    REFRESHED_BY_NOTIFICATIONS.forEach((key) => void queryClient.invalidateQueries({ queryKey: [key] }));
  });

  const markRead = useMutation({
    mutationFn: notificationApi.markAllRead,
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: ['notifications'] }),
  });

  const unread = notifications.data?.unreadCount ?? 0;
  const items = notifications.data?.items.slice(0, 8) ?? [];

  return (
    <>
      <IconButton
        aria-label={unread > 0 ? t('Notifications, {{count}} non lue', { count: unread }) : t('Notifications')}
        aria-haspopup="menu"
        data-testid="notification-bell"
        onClick={(event) => {
          setAnchor(event.currentTarget);
          if (unread > 0) markRead.mutate();
        }}
      >
        <Badge badgeContent={unread} color="secondary" max={99}>
          <NotificationsOutlined />
        </Badge>
      </IconButton>
      <Menu
        anchorEl={anchor}
        open={Boolean(anchor)}
        onClose={() => setAnchor(null)}
        anchorOrigin={{ vertical: 'bottom', horizontal: 'right' }}
        transformOrigin={{ vertical: 'top', horizontal: 'right' }}
        slotProps={{ paper: { sx: { width: 360, maxWidth: 'calc(100vw - 32px)' } } }}
      >
        <Typography sx={{ px: 2, py: 1, fontWeight: 600 }}>{t("Notifications")}</Typography>
        <Divider />
        {items.length === 0 ? (
          <Typography color="text.secondary" sx={{ px: 2, py: 1.5 }}>
            {t("Aucune notification pour le moment.")}
          </Typography>
        ) : (
          items.map((item) => {
            const link = notificationLink(item);
            const content = (
              <Box sx={{ minWidth: 0, whiteSpace: 'normal' }}>
                <Typography sx={{ fontWeight: item.read ? 400 : 600 }}>{item.title}</Typography>
                <Typography variant="body2" color="text.secondary">
                  {item.message}
                </Typography>
                <Typography variant="body2" color="text.secondary">
                  {formatDateTime(item.timestamp)}
                </Typography>
              </Box>
            );
            const sx = { px: 2, py: 1.25, '&:not(:last-of-type)': { borderBottom: 1, borderColor: 'divider' } };
            return link ? (
              <MenuItem
                key={item.id ?? item.timestamp}
                sx={sx}
                onClick={() => {
                  setAnchor(null);
                  navigate(link);
                }}
              >
                {content}
              </MenuItem>
            ) : (
              <Box key={item.id ?? item.timestamp} sx={sx}>
                {content}
              </Box>
            );
          })
        )}
      </Menu>
    </>
  );
}

import { useTranslation } from 'react-i18next';
import { Box, Tooltip, Typography } from '@mui/material';
import { useRealtime } from '../realtime/RealtimeProvider';

const LABELS = {
  connected: 'Temps réel actif',
  connecting: 'Connexion…',
  disconnected: 'Hors ligne',
} as const;

/** Small indicator of the WebSocket connection, so users know whether dashboards are live. */
export function RealtimeStatus() {
  const { t } = useTranslation();
  const { state } = useRealtime();
  const color = state === 'connected' ? 'success.main' : state === 'connecting' ? 'warning.main' : 'text.disabled';
  return (
    <Tooltip title={t("Les tableaux de bord se mettent à jour automatiquement quand la connexion est active")}>
      <Box
        data-testid="realtime-status"
        data-state={state}
        sx={{ display: 'flex', alignItems: 'center', gap: 1 }}
        role="status"
      >
        <Box sx={{ width: 8, height: 8, borderRadius: '50%', bgcolor: color }} />
        <Typography variant="body2" color="text.secondary" sx={{ display: { xs: 'none', sm: 'block' } }}>
          {t(LABELS[state])}
        </Typography>
      </Box>
    </Tooltip>
  );
}

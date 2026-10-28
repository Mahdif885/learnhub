import { Box, Chip, Paper, Stack, Typography } from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { api } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { useRealtime, useSubscription } from '../realtime/RealtimeProvider';
import type { NotificationMessage, Role } from '../types';

const INTRO: Record<Role, string> = {
  APPRENANT: 'Retrouvez ici vos cours en cours, vos scores et vos certificats.',
  FORMATEUR: 'Suivez ici les inscriptions, la progression de vos apprenants et les résultats des quiz.',
  ADMIN: "Supervisez ici l'activité de la plateforme : comptes, cours publiés et statistiques.",
};

export function DashboardPage() {
  const { user } = useAuth();
  const { state } = useRealtime();
  const [feed, setFeed] = useState<NotificationMessage[]>([]);

  const health = useQuery({
    queryKey: ['health'],
    queryFn: () => api.get<{ status: string }>('/health').then((r) => r.data),
    refetchInterval: 30_000,
  });

  // Personal notifications pushed by the backend (RealtimeNotifier.notifyUser).
  useSubscription<NotificationMessage>('/user/queue/notifications', (message) =>
    setFeed((previous) => [message, ...previous].slice(0, 20)),
  );

  if (!user) return null;

  return (
    <Box sx={{ maxWidth: 1100 }}>
      <Typography variant="h2" component="h1" data-testid="dashboard-title" sx={{ mb: 1 }}>
        Bonjour {user.firstName}
      </Typography>
      <Typography color="text.secondary" sx={{ mb: 4, maxWidth: 640 }}>
        {INTRO[user.role]}
      </Typography>

      <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', lg: '2fr 1fr' }, gap: 3, alignItems: 'start' }}>
        <Paper variant="outlined" sx={{ p: 3 }}>
          <Typography variant="h4" component="h2" sx={{ mb: 2 }}>
            Activité en direct
          </Typography>
          {feed.length === 0 ? (
            <Typography color="text.secondary" data-testid="feed-empty">
              Les nouvelles de vos cours apparaîtront ici dès qu'elles arrivent : leçon terminée, quiz corrigé, certificat
              délivré.
            </Typography>
          ) : (
            <Stack component="ul" spacing={2} sx={{ listStyle: 'none', m: 0, p: 0 }}>
              {feed.map((item) => (
                <Box component="li" key={`${item.timestamp}-${item.type}`}>
                  <Typography sx={{ fontWeight: 600 }}>{item.title}</Typography>
                  <Typography color="text.secondary">{item.message}</Typography>
                  <Typography variant="body2" color="text.secondary">
                    {new Date(item.timestamp).toLocaleTimeString('fr-FR')}
                  </Typography>
                </Box>
              ))}
            </Stack>
          )}
        </Paper>

        <Paper variant="outlined" sx={{ p: 3 }}>
          <Typography variant="h4" component="h2" sx={{ mb: 2 }}>
            État des services
          </Typography>
          <Stack spacing={1.5}>
            <ServiceRow
              label="API"
              ok={health.data?.status === 'UP'}
              pending={health.isLoading}
              okText="Disponible"
              koText="Injoignable"
            />
            <ServiceRow
              label="Temps réel"
              ok={state === 'connected'}
              pending={state === 'connecting'}
              okText="Connecté"
              koText="Déconnecté"
            />
          </Stack>
        </Paper>
      </Box>
    </Box>
  );
}

function ServiceRow({
  label,
  ok,
  pending,
  okText,
  koText,
}: {
  label: string;
  ok: boolean;
  pending: boolean;
  okText: string;
  koText: string;
}) {
  return (
    <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
      <Typography>{label}</Typography>
      <Chip
        size="small"
        label={pending ? 'Vérification…' : ok ? okText : koText}
        color={pending ? 'default' : ok ? 'success' : 'error'}
        variant={ok ? 'filled' : 'outlined'}
      />
    </Box>
  );
}

import AllInclusiveOutlined from '@mui/icons-material/AllInclusiveOutlined';
import AutoAwesome from '@mui/icons-material/AutoAwesome';
import Check from '@mui/icons-material/Check';
import WorkspacePremiumOutlined from '@mui/icons-material/WorkspacePremiumOutlined';
import { Alert, Box, Button, Chip, Paper, Stack, Typography } from '@mui/material';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import type { ReactNode } from 'react';
import { Link as RouterLink, useNavigate } from 'react-router-dom';
import { parseApiError } from '../../api/client';
import { catalogApi } from '../../api/courses';
import { goToPayment, paymentApi } from '../../api/payments';
import { useAuth } from '../../auth/AuthContext';
import { CourseCard } from '../../components/course/CourseCard';
import { formatDate, formatPrice } from '../../lib/format';
import { usePaymentConfig } from '../../lib/usePaymentConfig';
import { tokens } from '../../theme/theme';

const BENEFITS: { icon: ReactNode; text: string }[] = [
  { icon: <AllInclusiveOutlined />, text: 'Tous les cours payants, sans les acheter un par un' },
  { icon: <WorkspacePremiumOutlined />, text: 'Un certificat vérifiable pour chaque cours terminé' },
  { icon: <AutoAwesome />, text: 'Le tuteur IA dans chaque leçon' },
  { icon: <Check />, text: 'Sans engagement : résiliable en un clic, actif jusqu’à la fin du mois payé' },
];

/** Premium: what it includes, and the learner's subscription. */
export function PremiumPage() {
  const { user } = useAuth();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const config = usePaymentConfig();
  const subscription = useQuery({ queryKey: ['subscription'], queryFn: paymentApi.subscription, enabled: Boolean(user) });
  const paidCourses = useQuery({ queryKey: ['catalog', 'premium'], queryFn: () => catalogApi.search({ page: 0, size: 48 }) });

  const subscribe = useMutation({
    mutationFn: () => paymentApi.checkout('PREMIUM'),
    onSuccess: (r) => goToPayment(r.redirectUrl, navigate),
  });
  const renewal = useMutation({
    mutationFn: (renew: boolean) => paymentApi.setRenewal(renew),
    onSuccess: (data) => queryClient.setQueryData(['subscription'], data),
  });

  const price = config.data ? formatPrice(config.data.premiumMonthlyCents, config.data.currency) : '';
  const sub = subscription.data;
  const courses = paidCourses.data?.content.filter((c) => c.priceCents) ?? [];

  return (
    <Box sx={{ maxWidth: 1100 }}>
      <Paper sx={{ borderRadius: '20px', p: { xs: 3, md: 5 }, mb: 4, background: `linear-gradient(120deg, ${tokens.ink}, ${tokens.green})` }}>
        <Chip label="Premium" sx={{ bgcolor: tokens.saffron, color: tokens.ink, fontWeight: 700, mb: 2 }} />
        <Typography variant="h1" sx={{ color: '#F4F7F6', mb: 1.5, fontSize: { xs: '2.1rem', md: '2.8rem' } }}>
          Tous les cours payants, un seul abonnement
        </Typography>
        <Typography sx={{ color: 'rgba(244,247,246,0.8)', fontSize: '1.1rem', mb: 3 }}>
          {price ? `${price} par mois, ` : ''}sans engagement.
        </Typography>

        {sub?.active ? (
          <Box sx={{ bgcolor: 'rgba(244,247,246,0.1)', borderRadius: '12px', p: 2.5, maxWidth: 560 }} data-testid="premium-active">
            <Typography sx={{ color: '#F4F7F6', fontWeight: 700, mb: 0.5 }}>Votre abonnement Premium est actif</Typography>
            <Typography sx={{ color: 'rgba(244,247,246,0.8)', mb: 2 }}>
              {sub.cancelAtPeriodEnd
                ? `Il se termine le ${formatDate(sub.currentPeriodEnd!)} : il ne sera pas renouvelé.`
                : `Prochain renouvellement le ${formatDate(sub.currentPeriodEnd!)}, ${formatPrice(sub.monthlyCents, sub.currency)}.`}
            </Typography>
            <Button
              variant="outlined"
              disabled={renewal.isPending}
              onClick={() => renewal.mutate(sub.cancelAtPeriodEnd)}
              sx={{ color: '#F4F7F6', borderColor: 'rgba(244,247,246,0.6)' }}
            >
              {sub.cancelAtPeriodEnd ? 'Reprendre le renouvellement' : 'Résilier'}
            </Button>
          </Box>
        ) : user ? (
          <Button
            variant="contained"
            color="secondary"
            size="large"
            disabled={subscribe.isPending}
            onClick={() => subscribe.mutate()}
            data-testid="subscribe-premium"
          >
            {subscribe.isPending ? 'Redirection…' : `Passer à Premium${price ? ` – ${price}/mois` : ''}`}
          </Button>
        ) : (
          <Button variant="contained" color="secondary" size="large" component={RouterLink} to="/register">
            Créer un compte
          </Button>
        )}
        {(subscribe.isError || renewal.isError) && (
          <Alert severity="error" sx={{ mt: 2, maxWidth: 560 }}>
            {parseApiError(subscribe.error ?? renewal.error).message}
          </Alert>
        )}
      </Paper>

      <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr' }, gap: 2, mb: 5 }}>
        {BENEFITS.map((b) => (
          <Stack key={b.text} direction="row" spacing={1.5} sx={{ alignItems: 'center' }}>
            <Box aria-hidden sx={{ color: 'primary.main', display: 'flex' }}>
              {b.icon}
            </Box>
            <Typography>{b.text}</Typography>
          </Stack>
        ))}
      </Box>

      {courses.length > 0 && (
        <>
          <Typography variant="h3" component="h2" sx={{ mb: 2.5 }}>
            Les cours inclus
          </Typography>
          <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr', lg: 'repeat(3, 1fr)' }, gap: 2.5, mb: 4 }}>
            {courses.map((c) => (
              <CourseCard key={c.id} course={c} />
            ))}
          </Box>
        </>
      )}
      {user && (
        <Button component={RouterLink} to="/purchases">
          Voir mes achats
        </Button>
      )}
    </Box>
  );
}

import CreditCard from '@mui/icons-material/CreditCard';
import LockOutlined from '@mui/icons-material/LockOutlined';
import { Alert, Box, Button, Divider, Paper, Stack, TextField, Typography } from '@mui/material';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useNavigate, useParams } from 'react-router-dom';
import { parseApiError } from '../../api/client';
import { paymentApi } from '../../api/payments';
import { ErrorState, Loading } from '../../components/QueryState';
import { formatPrice } from '../../lib/format';

/**
 * Payment page of the built-in simulated provider: looks like a checkout, moves no money.
 * Used when Stripe is not configured, and by the automated tests.
 */
export function SimulatedCheckoutPage() {
  const { purchaseId = '' } = useParams();
  const id = Number(purchaseId);
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const purchase = useQuery({ queryKey: ['purchase', id], queryFn: () => paymentApi.purchase(id) });

  const pay = useMutation({
    mutationFn: () => paymentApi.paySimulated(id),
    onSuccess: async () => {
      await queryClient.invalidateQueries();
      navigate(`/payment/return?purchase=${id}`, { replace: true });
    },
  });
  const cancel = useMutation({
    mutationFn: () => paymentApi.cancel(id),
    onSettled: () => navigate(`/payment/cancel?purchase=${id}`, { replace: true }),
  });

  if (purchase.isLoading) return <Loading />;
  if (purchase.isError) return <ErrorState error={purchase.error} onRetry={() => purchase.refetch()} />;
  if (!purchase.data) return null;
  const p = purchase.data;
  const label = p.type === 'PREMIUM' ? 'LearnHub Premium, abonnement mensuel' : p.courseTitle;
  const price = formatPrice(p.amountCents, p.currency);

  if (p.status !== 'PENDING') {
    return (
      <Alert severity="info" sx={{ maxWidth: 560 }}>
        Ce paiement est déjà {p.status === 'PAID' ? 'réglé' : 'annulé'}.
      </Alert>
    );
  }

  return (
    <Box sx={{ maxWidth: 880, mx: 'auto' }}>
      <Alert severity="warning" sx={{ mb: 3 }} data-testid="simulated-banner">
        <strong>Paiement simulé</strong> : environnement de démonstration, aucune carte n'est débitée et aucune donnée bancaire
        n'est envoyée.
      </Alert>
      <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1fr 1fr' }, gap: 3 }}>
        <Paper variant="outlined" sx={{ p: 3 }}>
          <Typography color="text.secondary">Votre commande</Typography>
          <Typography variant="h4" component="h1" sx={{ mt: 0.5, mb: 2 }}>
            {label}
          </Typography>
          <Divider sx={{ mb: 2 }} />
          <Stack direction="row" sx={{ justifyContent: 'space-between' }}>
            <Typography>Total{p.type === 'PREMIUM' ? ' par mois' : ''}</Typography>
            <Typography sx={{ fontWeight: 700, fontSize: '1.3rem' }}>{price}</Typography>
          </Stack>
          {p.type === 'PREMIUM' && (
            <Typography variant="body2" color="text.secondary" sx={{ mt: 1.5 }}>
              Renouvelé chaque mois, résiliable à tout moment depuis la page Premium.
            </Typography>
          )}
        </Paper>
        <Paper
          variant="outlined"
          component="form"
          sx={{ p: 3 }}
          onSubmit={(e) => {
            e.preventDefault();
            pay.mutate();
          }}
        >
          <Stack direction="row" spacing={1} sx={{ alignItems: 'center', mb: 2 }}>
            <CreditCard color="primary" />
            <Typography variant="h5" component="h2">
              Carte de test
            </Typography>
          </Stack>
          <Stack spacing={2}>
            <TextField label="Numéro de carte" value="4242 4242 4242 4242" slotProps={{ htmlInput: { readOnly: true } }} />
            <Stack direction="row" spacing={2}>
              <TextField label="Expiration" value="12/34" slotProps={{ htmlInput: { readOnly: true } }} />
              <TextField label="CVC" value="123" slotProps={{ htmlInput: { readOnly: true } }} />
            </Stack>
          </Stack>
          {pay.isError && (
            <Alert severity="error" sx={{ mt: 2 }}>
              {parseApiError(pay.error).message}
            </Alert>
          )}
          <Button
            type="submit"
            variant="contained"
            size="large"
            fullWidth
            startIcon={<LockOutlined />}
            disabled={pay.isPending}
            sx={{ mt: 3 }}
            data-testid="simulated-pay"
          >
            {pay.isPending ? 'Paiement…' : `Payer ${price}`}
          </Button>
          <Button fullWidth sx={{ mt: 1 }} onClick={() => cancel.mutate()} disabled={cancel.isPending}>
            Annuler et revenir
          </Button>
        </Paper>
      </Box>
    </Box>
  );
}

import CheckCircle from '@mui/icons-material/CheckCircle';
import { Alert, Box, Button, CircularProgress, Paper, Stack, Typography } from '@mui/material';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useEffect } from 'react';
import { Link as RouterLink, useSearchParams } from 'react-router-dom';
import { parseApiError } from '../../api/client';
import { paymentApi } from '../../api/payments';
import { formatPrice } from '../../lib/format';
import { tokens } from '../../theme/theme';

/**
 * Back from the payment page. The backend asks the provider whether the payment went through; a card that
 * needs a few seconds is checked again, up to a minute.
 */
export function PaymentReturnPage() {
  const [params] = useSearchParams();
  const sessionId = params.get('session_id') ?? undefined;
  const purchaseId = params.get('purchase') ? Number(params.get('purchase')) : undefined;
  const queryClient = useQueryClient();

  const result = useQuery({
    queryKey: ['payment-confirm', sessionId, purchaseId],
    queryFn: () => paymentApi.confirm({ sessionId, purchaseId }),
    refetchInterval: (query) => (query.state.data?.status === 'PENDING' && query.state.dataUpdateCount < 20 ? 3000 : false),
  });
  const paid = result.data?.status === 'PAID';

  useEffect(() => {
    if (paid) void queryClient.invalidateQueries({ predicate: (q) => q.queryKey[0] !== 'payment-confirm' });
  }, [paid, queryClient]);

  if (result.isError) {
    return (
      <Alert severity="error" sx={{ maxWidth: 600 }}>
        {parseApiError(result.error).message}
      </Alert>
    );
  }
  const p = result.data;
  if (!p || p.status === 'PENDING') {
    return (
      <Stack spacing={2} sx={{ alignItems: 'center', py: 8 }} role="status">
        <CircularProgress />
        <Typography>Confirmation du paiement…</Typography>
      </Stack>
    );
  }
  if (p.status === 'CANCELED') {
    return <Alert severity="info">Ce paiement a été annulé : rien n'a été débité.</Alert>;
  }
  return (
    <Paper variant="outlined" sx={{ maxWidth: 620, mx: 'auto', p: { xs: 3, sm: 5 }, textAlign: 'center', borderColor: tokens.saffron }} data-testid="payment-success">
      <CheckCircle sx={{ fontSize: 56, color: 'success.main', mb: 1 }} />
      <Typography variant="h2" component="h1" sx={{ mb: 1 }}>
        Paiement confirmé
      </Typography>
      <Typography color="text.secondary" sx={{ mb: 3 }}>
        {p.type === 'PREMIUM'
          ? `Bienvenue dans Premium (${formatPrice(p.amountCents, p.currency)} par mois) : tous les cours payants sont ouverts.`
          : `« ${p.courseTitle} » est à vous, pour toujours (${formatPrice(p.amountCents, p.currency)}).`}
      </Typography>
      <Box>
        {p.type === 'COURSE' && p.courseSlug ? (
          <Button variant="contained" size="large" component={RouterLink} to={`/catalog/${p.courseSlug}`}>
            Commencer le cours
          </Button>
        ) : (
          <Button variant="contained" size="large" component={RouterLink} to="/catalog">
            Choisir un cours
          </Button>
        )}
      </Box>
    </Paper>
  );
}

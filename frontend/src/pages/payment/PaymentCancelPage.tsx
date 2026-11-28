import { Alert, Button, Stack } from '@mui/material';
import { useEffect } from 'react';
import { Link as RouterLink, useSearchParams } from 'react-router-dom';
import { paymentApi } from '../../api/payments';

/** The learner left the payment page: nothing was charged. */
export function PaymentCancelPage() {
  const [params] = useSearchParams();
  const purchaseId = Number(params.get('purchase'));

  useEffect(() => {
    if (purchaseId) void paymentApi.cancel(purchaseId).catch(() => undefined);
  }, [purchaseId]);

  return (
    <Stack spacing={2} sx={{ maxWidth: 600 }}>
      <Alert severity="info">Paiement annulé : rien n'a été débité.</Alert>
      <Stack direction="row" spacing={1.5}>
        <Button variant="contained" component={RouterLink} to="/catalog">
          Retour au catalogue
        </Button>
        <Button component={RouterLink} to="/premium">
          Découvrir Premium
        </Button>
      </Stack>
    </Stack>
  );
}

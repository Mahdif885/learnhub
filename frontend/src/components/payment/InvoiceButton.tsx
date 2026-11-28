import ReceiptLongOutlined from '@mui/icons-material/ReceiptLongOutlined';
import { Button } from '@mui/material';
import { useState } from 'react';
import { parseApiError } from '../../api/client';
import { paymentApi } from '../../api/payments';

/** "Facture" button of a purchase row: downloads the PDF invoice; a failure shows on the button. */
export function InvoiceButton({ purchaseId, label }: { purchaseId: number; label: string }) {
  const [pending, setPending] = useState(false);
  const [error, setError] = useState<string | null>(null);
  return (
    <Button
      size="small"
      startIcon={<ReceiptLongOutlined />}
      disabled={pending}
      color={error ? 'error' : 'primary'}
      title={error ?? undefined}
      aria-label={`Télécharger la facture : ${label}`}
      data-testid="download-invoice"
      sx={{ whiteSpace: 'nowrap' }}
      onClick={async () => {
        setPending(true);
        setError(null);
        try {
          await paymentApi.downloadInvoice(purchaseId);
        } catch (e) {
          setError(parseApiError(e).message);
        } finally {
          setPending(false);
        }
      }}
    >
      {pending ? 'Préparation…' : error ? 'Réessayer' : 'Facture (PDF)'}
    </Button>
  );
}

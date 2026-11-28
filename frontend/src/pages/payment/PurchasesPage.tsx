import { Box, Link, Paper, Table, TableBody, TableCell, TableContainer, TableHead, TableRow, Typography } from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import { Link as RouterLink } from 'react-router-dom';
import { paymentApi } from '../../api/payments';
import { ErrorState, Loading } from '../../components/QueryState';
import { InvoiceButton } from '../../components/payment/InvoiceButton';
import { formatDate, formatPrice } from '../../lib/format';

/** The learner's paid purchases: courses and Premium months. */
export function PurchasesPage() {
  const purchases = useQuery({ queryKey: ['purchases'], queryFn: paymentApi.mine });

  return (
    <Box sx={{ maxWidth: 900 }}>
      <Typography variant="h2" component="h1" sx={{ mb: 1 }}>
        Mes achats
      </Typography>
      <Typography color="text.secondary" sx={{ mb: 3 }}>
        Vos cours achetés et vos mois Premium, avec leur facture PDF.{' '}
        <Link component={RouterLink} to="/premium">
          Gérer mon abonnement
        </Link>
      </Typography>
      {purchases.isLoading && <Loading />}
      {purchases.isError && <ErrorState error={purchases.error} onRetry={() => purchases.refetch()} />}
      {purchases.data && purchases.data.length === 0 && <Typography color="text.secondary">Aucun achat pour le moment.</Typography>}
      {purchases.data && purchases.data.length > 0 && (
        <TableContainer component={Paper} variant="outlined" tabIndex={0} role="region" aria-label="Mes achats">
          <Table size="small">
            <TableHead>
              <TableRow>
                <TableCell>Date</TableCell>
                <TableCell>Achat</TableCell>
                <TableCell align="right">Montant</TableCell>
                <TableCell align="right" sx={{ display: { xs: 'none', sm: 'table-cell' } }}>
                  Facture
                </TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {purchases.data.map((p) => (
                <TableRow key={p.id} data-testid="purchase-row">
                  <TableCell>{p.paidAt ? formatDate(p.paidAt) : '–'}</TableCell>
                  <TableCell>
                    {p.type === 'PREMIUM' ? (
                      'Premium, un mois'
                    ) : (
                      <Link component={RouterLink} to={`/catalog/${p.courseSlug}`}>
                        {p.courseTitle}
                      </Link>
                    )}
                    {p.provider === 'simulated' && (
                      <Typography component="span" variant="body2" color="text.secondary">
                        {' '}
                        (paiement simulé)
                      </Typography>
                    )}
                    <Box sx={{ display: { xs: 'block', sm: 'none' }, mt: 0.5, ml: -0.5 }}>
                      <InvoiceButton purchaseId={p.id} label={p.type === 'PREMIUM' ? 'Premium' : (p.courseTitle ?? '')} />
                    </Box>
                  </TableCell>
                  <TableCell align="right">{formatPrice(p.amountCents, p.currency)}</TableCell>
                  <TableCell align="right" sx={{ display: { xs: 'none', sm: 'table-cell' }, whiteSpace: 'nowrap' }}>
                    <InvoiceButton purchaseId={p.id} label={p.type === 'PREMIUM' ? 'Premium' : (p.courseTitle ?? '')} />
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </TableContainer>
      )}
    </Box>
  );
}

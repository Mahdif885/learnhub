import { Box, Link, Paper, Table, TableBody, TableCell, TableContainer, TableHead, TableRow, Typography } from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import { Link as RouterLink } from 'react-router-dom';
import { paymentApi } from '../../api/payments';
import { ErrorState, Loading } from '../../components/QueryState';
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
        Vos cours achetés et vos mois Premium.{' '}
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
                  </TableCell>
                  <TableCell align="right">{formatPrice(p.amountCents, p.currency)}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </TableContainer>
      )}
    </Box>
  );
}

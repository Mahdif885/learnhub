import { useQuery } from '@tanstack/react-query';
import { paymentApi } from '../api/payments';

/** Currency, Premium price and provider, fetched once. */
export function usePaymentConfig() {
  return useQuery({ queryKey: ['payment-config'], queryFn: paymentApi.config, staleTime: Infinity });
}

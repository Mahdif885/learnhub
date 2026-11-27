import type { PaymentConfig, Purchase, PurchaseType, Subscription } from '../types/payment';
import { api } from './client';

export const paymentApi = {
  config: () => api.get<PaymentConfig>('/payments/config').then((r) => r.data),
  checkout: (type: PurchaseType, courseId?: number) =>
    api.post<{ purchaseId: number; redirectUrl: string }>('/payments/checkout', { type, courseId }).then((r) => r.data),
  confirm: (params: { sessionId?: string; purchaseId?: number }) => api.post<Purchase>('/payments/confirm', params).then((r) => r.data),
  purchase: (id: number) => api.get<Purchase>(`/payments/purchases/${id}`).then((r) => r.data),
  paySimulated: (id: number) => api.post<Purchase>(`/payments/purchases/${id}/pay`).then((r) => r.data),
  cancel: (id: number) => api.post(`/payments/purchases/${id}/cancel`),
  mine: () => api.get<Purchase[]>('/payments/mine').then((r) => r.data),
  subscription: () => api.get<Subscription>('/payments/subscription').then((r) => r.data),
  setRenewal: (renew: boolean) =>
    api.post<Subscription>(`/payments/subscription/${renew ? 'resume' : 'cancel'}`).then((r) => r.data),
};

/** Sends the browser to the payment page: Stripe (absolute URL) or the simulated checkout (path in the app). */
export function goToPayment(redirectUrl: string, navigate: (path: string) => void) {
  if (redirectUrl.startsWith('/')) navigate(redirectUrl);
  else window.location.assign(redirectUrl);
}

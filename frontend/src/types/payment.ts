export type PurchaseType = 'COURSE' | 'PREMIUM';
export type PaymentStatus = 'PENDING' | 'PAID' | 'CANCELED';

export interface PaymentConfig {
  /** "stripe" or "simulated" */
  provider: string;
  currency: string;
  premiumMonthlyCents: number;
}

export interface Purchase {
  id: number;
  type: PurchaseType;
  courseId: number | null;
  courseTitle: string | null;
  courseSlug: string | null;
  amountCents: number;
  currency: string;
  provider: string;
  status: PaymentStatus;
  createdAt: string;
  paidAt: string | null;
}

export interface Subscription {
  active: boolean;
  cancelAtPeriodEnd: boolean;
  currentPeriodEnd: string | null;
  monthlyCents: number;
  currency: string;
  provider: string;
}

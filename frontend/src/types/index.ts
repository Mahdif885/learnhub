export type Role = 'ADMIN' | 'FORMATEUR' | 'APPRENANT';

export interface User {
  id: number;
  email: string;
  firstName: string;
  lastName: string;
  role: Role;
  bio: string | null;
  createdAt: string;
  /** Confirmed through the link e-mailed at sign-up */
  emailVerified: boolean;
}

export interface AuthResponse {
  /** Null when the new account must first confirm its e-mail address */
  token: string | null;
  expiresAt: string | null;
  user: User;
  verificationRequired: boolean;
}

/** Error body returned by every backend endpoint (ErrorResponse.java). */
export interface ApiError {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  fieldErrors: Record<string, string>;
}

/** A notification: saved ones have an id; course activity events (live only) do not. */
export interface NotificationMessage {
  id: number | null;
  type: string;
  title: string;
  message: string;
  data: Record<string, unknown>;
  read: boolean;
  timestamp: string;
}

export interface NotificationList {
  items: NotificationMessage[];
  unreadCount: number;
}

export const ROLE_LABELS: Record<Role, string> = {
  ADMIN: 'Administrateur',
  FORMATEUR: 'Formateur',
  APPRENANT: 'Apprenant',
};

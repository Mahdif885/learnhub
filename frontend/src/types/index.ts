export type Role = 'ADMIN' | 'FORMATEUR' | 'APPRENANT';

export interface User {
  id: number;
  email: string;
  firstName: string;
  lastName: string;
  role: Role;
  bio: string | null;
  createdAt: string;
}

export interface AuthResponse {
  token: string;
  expiresAt: string;
  user: User;
}

/** Error body returned by every backend endpoint (ErrorResponse.java). */
export interface ApiError {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  fieldErrors: Record<string, string>;
}

export interface NotificationMessage {
  type: string;
  title: string;
  message: string;
  data: Record<string, unknown>;
  timestamp: string;
}

export const ROLE_LABELS: Record<Role, string> = {
  ADMIN: 'Administrateur',
  FORMATEUR: 'Formateur',
  APPRENANT: 'Apprenant',
};

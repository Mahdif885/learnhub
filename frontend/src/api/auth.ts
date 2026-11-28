import { api } from './client';
import type { AuthResponse, Role, User } from '../types';

export interface RegisterPayload {
  email: string;
  password: string;
  firstName: string;
  lastName: string;
  role: Exclude<Role, 'ADMIN'>;
}

export const authApi = {
  login: (email: string, password: string) =>
    api.post<AuthResponse>('/auth/login', { email, password }).then((r) => r.data),
  register: (payload: RegisterPayload) => api.post<AuthResponse>('/auth/register', payload).then((r) => r.data),
  me: () => api.get<User>('/auth/me').then((r) => r.data),
  forgotPassword: (email: string) => api.post('/auth/forgot-password', { email }),
  resetPassword: (token: string, password: string) => api.post('/auth/reset-password', { token, password }),
  resendVerificationTo: (email: string) => api.post('/auth/resend-verification', { email }),
  verifyEmail: (token: string) => api.post<AuthResponse>('/auth/verify-email', { token }).then((r) => r.data),
  updateProfile: (profile: { firstName: string; lastName: string; bio: string | null }) =>
    api.put<User>('/me/profile', profile).then((r) => r.data),
  changePassword: (currentPassword: string, newPassword: string) =>
    api.put<AuthResponse>('/me/password', { currentPassword, newPassword }).then((r) => r.data),
  resendVerification: () => api.post('/me/verification-email'),
};

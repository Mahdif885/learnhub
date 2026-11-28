import axios, { AxiosError } from 'axios';
import type { ApiError } from '../types';

const TOKEN_KEY = 'learnhub.token';

export const tokenStorage = {
  get: (): string | null => {
    try {
      return localStorage.getItem(TOKEN_KEY);
    } catch {
      return null;
    }
  },
  set: (token: string) => {
    try {
      localStorage.setItem(TOKEN_KEY, token);
    } catch {
      /* storage unavailable (private mode): session lasts until reload */
    }
  },
  clear: () => {
    try {
      localStorage.removeItem(TOKEN_KEY);
    } catch {
      /* ignore */
    }
  },
};

/** Shared HTTP client: base URL /api, JWT attached to every request. */
export const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || '/api',
  timeout: 30_000,
});

api.interceptors.request.use((config) => {
  const token = tokenStorage.get();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

/** Fired when the backend answers 401 on an authenticated call, so the app can log out. */
export const SESSION_EXPIRED_EVENT = 'learnhub:session-expired';

api.interceptors.response.use(
  (response) => response,
  (error: AxiosError) => {
    const isAuthCall = error.config?.url?.startsWith('/auth/login') || error.config?.url?.startsWith('/auth/register');
    if (error.response?.status === 401 && !isAuthCall && tokenStorage.get()) {
      tokenStorage.clear();
      window.dispatchEvent(new Event(SESSION_EXPIRED_EVENT));
    }
    return Promise.reject(error);
  },
);

/** The machine-readable reason of an API failure (the {@code error} field), e.g. EMAIL_NOT_VERIFIED. */
export function apiErrorCode(error: unknown): string | null {
  if (!axios.isAxiosError(error)) return null;
  return (error.response?.data as Partial<ApiError> | undefined)?.error ?? null;
}

/** Extracts a readable message (and field errors) from any API failure. */
export function parseApiError(error: unknown): { message: string; fieldErrors: Record<string, string> } {
  if (axios.isAxiosError(error)) {
    const body = error.response?.data as Partial<ApiError> | undefined;
    if (body?.message) {
      return { message: body.message, fieldErrors: body.fieldErrors ?? {} };
    }
    if (!error.response) {
      return { message: 'Le serveur ne répond pas. Vérifiez que le backend est démarré.', fieldErrors: {} };
    }
    return { message: `Erreur ${error.response.status}`, fieldErrors: {} };
  }
  return { message: 'Une erreur inattendue est survenue.', fieldErrors: {} };
}

/** Builds a URL usable in <video src> / <a href>, which cannot send the Authorization header. */
export function mediaUrl(contentPath: string): string {
  const base = import.meta.env.VITE_API_URL || '/api';
  const token = tokenStorage.get();
  return `${base}${contentPath}${token ? `?access_token=${encodeURIComponent(token)}` : ''}`;
}

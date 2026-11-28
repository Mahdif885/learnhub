import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import { authApi, type RegisterPayload } from '../api/auth';
import { SESSION_EXPIRED_EVENT, tokenStorage } from '../api/client';
import type { AuthResponse, User } from '../types';

interface AuthState {
  user: User | null;
  token: string | null;
  /** True while the stored token is being checked on first load. */
  initializing: boolean;
  login: (email: string, password: string) => Promise<User>;
  /** Resolves to null when the account must confirm its e-mail address before logging in. */
  register: (payload: RegisterPayload) => Promise<User | null>;
  logout: () => void;
  /** Replaces the session after a password change (the server issues a new token). */
  applySession: (response: AuthResponse) => User;
  /** Updates the signed-in user after a profile change or an e-mail confirmation. */
  setUser: (user: User) => void;
}

const AuthContext = createContext<AuthState | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient();
  const [token, setToken] = useState<string | null>(() => tokenStorage.get());
  const [user, setUser] = useState<User | null>(null);
  const [initializing, setInitializing] = useState<boolean>(() => tokenStorage.get() !== null);

  const logout = useCallback(() => {
    tokenStorage.clear();
    setToken(null);
    setUser(null);
    queryClient.clear();
  }, [queryClient]);

  // Restore the session from the stored token on first load.
  useEffect(() => {
    if (!tokenStorage.get()) return;
    authApi
      .me()
      .then(setUser)
      .catch(() => logout())
      .finally(() => setInitializing(false));
  }, [logout]);

  // The API client signals expired tokens; log out everywhere.
  useEffect(() => {
    const onExpired = () => logout();
    window.addEventListener(SESSION_EXPIRED_EVENT, onExpired);
    return () => window.removeEventListener(SESSION_EXPIRED_EVENT, onExpired);
  }, [logout]);

  const applySession = useCallback((response: AuthResponse) => {
    if (!response.token) throw new Error('No session: e-mail address not confirmed');
    tokenStorage.set(response.token);
    setToken(response.token);
    setUser(response.user);
    return response.user;
  }, []);

  const login = useCallback(
    (email: string, password: string) => authApi.login(email, password).then(applySession),
    [applySession],
  );

  const register = useCallback(
    (payload: RegisterPayload) =>
      authApi.register(payload).then((response) => (response.verificationRequired && !response.token ? null : applySession(response))),
    [applySession],
  );

  const value = useMemo(
    () => ({ user, token, initializing, login, register, logout, applySession, setUser }),
    [user, token, initializing, login, register, logout, applySession],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthState {
  const context = useContext(AuthContext);
  if (!context) throw new Error('useAuth must be used inside <AuthProvider>');
  return context;
}

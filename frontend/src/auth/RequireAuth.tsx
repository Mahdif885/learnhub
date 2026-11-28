import { Box, CircularProgress } from '@mui/material';
import { Navigate, Outlet, useLocation } from 'react-router-dom';
import type { Role } from '../types';
import { LandingPage } from '../pages/LandingPage';
import { useAuth } from './AuthContext';

/**
 * Guards a group of routes: redirects to /login when signed out (except the root, which shows the
 * public home page), to /forbidden when the role is not allowed.
 */
export function RequireAuth({ roles }: { roles?: Role[] }) {
  const { user, initializing } = useAuth();
  const location = useLocation();

  if (initializing) {
    return (
      <Box sx={{ display: 'grid', placeItems: 'center', minHeight: '60vh' }}>
        <CircularProgress aria-label="Chargement de la session" />
      </Box>
    );
  }
  if (!user) {
    // Visitors get the public home page at the root, every other page asks them to sign in
    if (!roles && location.pathname === '/') return <LandingPage />;
    // The catalog, course and trainer pages are public, like a shop window; enrolling needs an account
    if (!roles && /^\/(catalog(\/[^/]+)?|premium|trainers\/\d+)\/?$/.test(location.pathname)) return <Outlet />;
    return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  }
  if (roles && !roles.includes(user.role)) {
    return <Navigate to="/forbidden" replace />;
  }
  return <Outlet />;
}

/** Sends already signed-in users away from the login and sign-up pages. */
export function RedirectIfAuthenticated() {
  const { user, initializing } = useAuth();
  if (initializing) return null;
  return user ? <Navigate to="/" replace /> : <Outlet />;
}

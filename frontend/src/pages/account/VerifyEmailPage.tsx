import CheckCircleOutline from '@mui/icons-material/CheckCircleOutlineOutlined';
import { Alert, Box, Button, CircularProgress, Typography } from '@mui/material';
import { useEffect, useRef, useState } from 'react';
import { Link as RouterLink, useSearchParams } from 'react-router-dom';
import { authApi } from '../../api/auth';
import { parseApiError } from '../../api/client';
import { useAuth } from '../../auth/AuthContext';

/** Opened from the e-mailed link: /verify-email?token=... Works signed in or not. */
export function VerifyEmailPage() {
  const [params] = useSearchParams();
  const token = params.get('token') ?? '';
  const { user, setUser } = useAuth();
  const [state, setState] = useState<'pending' | 'done' | 'error'>(token ? 'pending' : 'error');
  const [error, setError] = useState(token ? '' : 'Ce lien est incomplet.');
  const started = useRef(false);

  useEffect(() => {
    // Once only, even in React's development double render: a link works a single time
    if (!token || started.current) return;
    started.current = true;
    authApi
      .verifyEmail(token)
      .then((verified) => {
        setState('done');
        if (user && user.id === verified.id) setUser(verified);
      })
      .catch((e) => {
        setState('error');
        setError(parseApiError(e).message);
      });
  }, [token, user, setUser]);

  if (state === 'pending') {
    return (
      <Box role="status" sx={{ display: 'flex', alignItems: 'center', gap: 2 }}>
        <CircularProgress size={24} aria-hidden />
        <Typography>Confirmation de votre adresse…</Typography>
      </Box>
    );
  }
  if (state === 'error') {
    return (
      <Box>
        <Typography variant="h2" component="h1" sx={{ mb: 2 }}>
          Lien non valable
        </Typography>
        <Alert severity="error" sx={{ mb: 3 }}>
          {error}
        </Alert>
        <Button component={RouterLink} to={user ? '/profile' : '/login'} variant="contained">
          {user ? 'Renvoyer un e-mail depuis mon profil' : 'Se connecter'}
        </Button>
      </Box>
    );
  }
  return (
    <Box role="status" data-testid="email-verified">
      <CheckCircleOutline sx={{ fontSize: 48, color: 'primary.main', mb: 2 }} />
      <Typography variant="h2" component="h1" sx={{ mb: 1.5 }}>
        Adresse confirmée
      </Typography>
      <Typography color="text.secondary" sx={{ mb: 3 }}>
        Merci ! Votre adresse e-mail est vérifiée : vous pourrez l'utiliser pour récupérer votre compte.
      </Typography>
      <Button component={RouterLink} to={user ? '/' : '/login'} variant="contained">
        {user ? 'Aller au tableau de bord' : 'Se connecter'}
      </Button>
    </Box>
  );
}

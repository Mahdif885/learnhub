import MarkEmailReadOutlined from '@mui/icons-material/MarkEmailReadOutlined';
import { Alert, Box, Button, Link, Stack, TextField, Typography } from '@mui/material';
import { useState, type FormEvent } from 'react';
import { Link as RouterLink } from 'react-router-dom';
import { authApi } from '../../api/auth';
import { parseApiError } from '../../api/client';

/** Asks for a reset link. The answer is the same whether the address has an account or not. */
export function ForgotPasswordPage() {
  const [email, setEmail] = useState('');
  const [sent, setSent] = useState(false);
  const [pending, setPending] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    if (!/^\S+@\S+\.\S+$/.test(email.trim())) {
      setError('Saisissez une adresse e-mail valide');
      return;
    }
    setPending(true);
    setError(null);
    try {
      await authApi.forgotPassword(email.trim());
      setSent(true);
    } catch (err) {
      setError(parseApiError(err).message);
    } finally {
      setPending(false);
    }
  };

  if (sent) {
    return (
      <Box role="status" data-testid="forgot-sent">
        <MarkEmailReadOutlined sx={{ fontSize: 48, color: 'primary.main', mb: 2 }} />
        <Typography variant="h2" component="h1" sx={{ mb: 1.5 }}>
          Vérifiez votre boîte de réception
        </Typography>
        <Typography color="text.secondary" sx={{ mb: 3 }}>
          Si un compte existe pour <strong>{email.trim()}</strong>, un lien pour choisir un nouveau mot de passe vient d'y être
          envoyé. Il est valable 1 heure. Pensez à regarder dans les courriers indésirables.
        </Typography>
        <Button component={RouterLink} to="/login" variant="contained">
          Retour à la connexion
        </Button>
      </Box>
    );
  }

  return (
    <Box component="form" noValidate onSubmit={submit}>
      <Typography variant="h2" component="h1" sx={{ mb: 1 }}>
        Mot de passe oublié
      </Typography>
      <Typography color="text.secondary" sx={{ mb: 4 }}>
        Indiquez l'adresse de votre compte : nous vous enverrons un lien pour choisir un nouveau mot de passe.
      </Typography>
      <Stack spacing={2.5}>
        {error && <Alert severity="error">{error}</Alert>}
        <TextField
          label="Adresse e-mail"
          type="email"
          autoComplete="email"
          autoFocus
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          slotProps={{ htmlInput: { 'data-testid': 'forgot-email' } }}
        />
        <Button type="submit" variant="contained" size="large" disabled={pending} data-testid="forgot-submit">
          {pending ? 'Envoi…' : 'Recevoir le lien'}
        </Button>
      </Stack>
      <Typography sx={{ mt: 3 }} color="text.secondary">
        <Link component={RouterLink} to="/login" sx={{ fontWeight: 600 }}>
          Retour à la connexion
        </Link>
      </Typography>
    </Box>
  );
}

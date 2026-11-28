import { useTranslation } from 'react-i18next';
import { zodResolver } from '@hookform/resolvers/zod';
import { Alert, Box, Button, Link, Stack, TextField, Typography } from '@mui/material';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { Link as RouterLink, useLocation, useNavigate } from 'react-router-dom';
import { z } from 'zod';
import { authApi } from '../api/auth';
import { apiErrorCode, parseApiError } from '../api/client';
import { useAuth } from '../auth/AuthContext';

const schema = z.object({
  email: z.email('Saisissez une adresse e-mail valide'),
  password: z.string().min(1, 'Saisissez votre mot de passe'),
});
type FormValues = z.infer<typeof schema>;

export function LoginPage() {
  const { t } = useTranslation();
  const { login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [error, setError] = useState<string | null>(null);
  const [unconfirmed, setUnconfirmed] = useState<string | null>(null);
  const [resent, setResent] = useState(false);
  const notice = (location.state as { notice?: string } | null)?.notice;
  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({ resolver: zodResolver(schema) });

  const onSubmit = async (values: FormValues) => {
    setError(null);
    setUnconfirmed(null);
    setResent(false);
    try {
      await login(values.email, values.password);
      const from = (location.state as { from?: string } | null)?.from ?? '/';
      navigate(from, { replace: true });
    } catch (e) {
      setError(parseApiError(e).message);
      if (apiErrorCode(e) === 'EMAIL_NOT_VERIFIED') setUnconfirmed(values.email);
    }
  };

  return (
    <Box component="form" noValidate onSubmit={handleSubmit(onSubmit)}>
      <Typography variant="h2" component="h1" sx={{ mb: 1 }}>
        {t("Connexion")}
      </Typography>
      <Typography color="text.secondary" sx={{ mb: 4 }}>
        {t("Reprenez là où vous vous étiez arrêté.")}
      </Typography>

      <Stack spacing={2.5}>
        {notice && !error && (
          <Alert severity="success" role="status">
            {notice}
          </Alert>
        )}
        {error && (
          <Alert
            severity={unconfirmed ? 'warning' : 'error'}
            data-testid="login-error"
            action={
              unconfirmed && !resent ? (
                <Button
                  color="inherit"
                  size="small"
                  onClick={() => {
                    setResent(true);
                    void authApi.resendVerificationTo(unconfirmed);
                  }}
                >
                  {t("Renvoyer l'e-mail")}
                </Button>
              ) : undefined
            }
          >
            {resent ? t('Si un nouvel e-mail pouvait être envoyé, il est en route : vérifiez votre boîte de réception.') : error}
          </Alert>
        )}
        <TextField
          label={t("Adresse e-mail")}
          type="email"
          autoComplete="email"
          autoFocus
          {...register('email')}
          error={Boolean(errors.email)}
          helperText={errors.email?.message && t(errors.email.message)}
          slotProps={{ htmlInput: { 'data-testid': 'login-email' } }}
        />
        <TextField
          label={t("Mot de passe")}
          type="password"
          autoComplete="current-password"
          {...register('password')}
          error={Boolean(errors.password)}
          helperText={errors.password?.message && t(errors.password.message)}
          slotProps={{ htmlInput: { 'data-testid': 'login-password' } }}
        />
        <Link component={RouterLink} to="/forgot-password" sx={{ alignSelf: 'flex-end', mt: '-8px !important' }} data-testid="forgot-link">
          {t("Mot de passe oublié ?")}
        </Link>
        <Button type="submit" variant="contained" size="large" disabled={isSubmitting} data-testid="login-submit">
          {isSubmitting ? t('Connexion…') : t('Se connecter')}
        </Button>
      </Stack>

      <Typography sx={{ mt: 3 }} color="text.secondary">
        {t("Pas encore de compte ?")}{' '}
        <Link component={RouterLink} to="/register" sx={{ fontWeight: 600 }}>
          {t("Créer un compte")}
        </Link>
      </Typography>
    </Box>
  );
}

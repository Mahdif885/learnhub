import { zodResolver } from '@hookform/resolvers/zod';
import { Alert, Box, Button, Link, Stack, TextField, Typography } from '@mui/material';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { Link as RouterLink, useNavigate, useSearchParams } from 'react-router-dom';
import { z } from 'zod';
import { authApi } from '../../api/auth';
import { parseApiError } from '../../api/client';
import { PASSWORD_HINT, passwordSchema } from '../../lib/password';

const schema = z
  .object({ password: passwordSchema, confirm: z.string() })
  .refine((v) => v.password === v.confirm, { path: ['confirm'], message: 'Les deux mots de passe ne correspondent pas' });
type FormValues = z.infer<typeof schema>;

/** Opened from the e-mailed link: /reset-password?token=... */
export function ResetPasswordPage() {
  const [params] = useSearchParams();
  const token = params.get('token') ?? '';
  const navigate = useNavigate();
  const [error, setError] = useState<string | null>(null);
  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({ resolver: zodResolver(schema) });

  const onSubmit = async (values: FormValues) => {
    setError(null);
    try {
      await authApi.resetPassword(token, values.password);
      navigate('/login', { replace: true, state: { notice: 'Mot de passe modifié : connectez-vous avec le nouveau.' } });
    } catch (e) {
      setError(parseApiError(e).message);
    }
  };

  if (!token) {
    return (
      <Alert severity="error" action={<Button color="inherit" component={RouterLink} to="/forgot-password">Nouveau lien</Button>}>
        Ce lien est incomplet. Demandez un nouveau lien de réinitialisation.
      </Alert>
    );
  }

  return (
    <Box component="form" noValidate onSubmit={handleSubmit(onSubmit)}>
      <Typography variant="h2" component="h1" sx={{ mb: 1 }}>
        Nouveau mot de passe
      </Typography>
      <Typography color="text.secondary" sx={{ mb: 4 }}>
        Choisissez le mot de passe de votre compte. Vos autres sessions seront déconnectées.
      </Typography>
      <Stack spacing={2.5}>
        {error && (
          <Alert severity="error" data-testid="reset-error">
            {error}{' '}
            <Link component={RouterLink} to="/forgot-password">
              Demander un nouveau lien
            </Link>
          </Alert>
        )}
        <TextField
          label="Nouveau mot de passe"
          type="password"
          autoComplete="new-password"
          autoFocus
          {...register('password')}
          error={Boolean(errors.password)}
          helperText={errors.password?.message ?? PASSWORD_HINT}
          slotProps={{ htmlInput: { 'data-testid': 'reset-password' } }}
        />
        <TextField
          label="Confirmez le mot de passe"
          type="password"
          autoComplete="new-password"
          {...register('confirm')}
          error={Boolean(errors.confirm)}
          helperText={errors.confirm?.message}
          slotProps={{ htmlInput: { 'data-testid': 'reset-confirm' } }}
        />
        <Button type="submit" variant="contained" size="large" disabled={isSubmitting} data-testid="reset-submit">
          {isSubmitting ? 'Enregistrement…' : 'Enregistrer le mot de passe'}
        </Button>
      </Stack>
    </Box>
  );
}

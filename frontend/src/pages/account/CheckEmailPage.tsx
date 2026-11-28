import MarkEmailUnreadOutlined from '@mui/icons-material/MarkEmailUnreadOutlined';
import { Alert, Box, Button, Link, Stack, Typography } from '@mui/material';
import { useMutation } from '@tanstack/react-query';
import { Link as RouterLink, useLocation } from 'react-router-dom';
import { authApi } from '../../api/auth';
import { parseApiError } from '../../api/client';

/** After sign-up, when the address must be confirmed before the first login. */
export function CheckEmailPage() {
  const location = useLocation();
  const email = (location.state as { email?: string } | null)?.email ?? '';
  const resend = useMutation({ mutationFn: () => authApi.resendVerificationTo(email) });

  return (
    <Box data-testid="check-email">
      <MarkEmailUnreadOutlined sx={{ fontSize: 52, color: 'primary.main', mb: 2 }} aria-hidden />
      <Typography variant="h2" component="h1" sx={{ mb: 1.5 }}>
        Confirmez votre adresse e-mail
      </Typography>
      <Typography sx={{ mb: 1.5 }}>
        Dernière étape : nous avons envoyé un lien de confirmation à{' '}
        {email ? <strong style={{ overflowWrap: 'anywhere' }}>{email}</strong> : 'votre adresse'}.
      </Typography>
      <Typography color="text.secondary" sx={{ mb: 3 }}>
        Ouvrez l'e-mail « Confirmez votre adresse e-mail » et cliquez sur le bouton : votre compte sera créé et vous serez
        connecté. Tant que l'adresse n'est pas confirmée, aucun compte n'existe. Le lien est valable 24 heures ; pensez à
        regarder dans les courriers indésirables.
      </Typography>
      {resend.isSuccess && (
        <Alert severity="success" role="status" sx={{ mb: 2 }}>
          Si un nouvel e-mail pouvait être envoyé, il est en route. Patientez une minute avant de redemander.
        </Alert>
      )}
      {resend.isError && (
        <Alert severity="error" sx={{ mb: 2 }}>
          {parseApiError(resend.error).message}
        </Alert>
      )}
      <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1.5}>
        <Button component={RouterLink} to="/login" variant="contained">
          Aller à la connexion
        </Button>
        {email && (
          <Button variant="outlined" onClick={() => resend.mutate()} disabled={resend.isPending || resend.isSuccess} data-testid="resend-link">
            Renvoyer l'e-mail
          </Button>
        )}
      </Stack>
      <Typography color="text.secondary" sx={{ mt: 3 }}>
        Mauvaise adresse ?{' '}
        <Link component={RouterLink} to="/register">
          Créer un compte avec une autre adresse
        </Link>
      </Typography>
    </Box>
  );
}

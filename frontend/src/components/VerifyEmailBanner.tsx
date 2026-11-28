import { Alert, Button } from '@mui/material';
import { useMutation } from '@tanstack/react-query';
import { useState } from 'react';
import { authApi } from '../api/auth';
import { parseApiError } from '../api/client';
import { useAuth } from '../auth/AuthContext';

const KEY = 'learnhub.verify-banner-hidden';

function hiddenForSession(): boolean {
  try {
    return sessionStorage.getItem(KEY) === '1';
  } catch {
    return false;
  }
}

/** Reminds a new account to confirm its e-mail address; can be hidden for the browser session. */
export function VerifyEmailBanner() {
  const { user } = useAuth();
  const [hidden, setHidden] = useState(hiddenForSession);
  const [result, setResult] = useState<string | null>(null);
  const resend = useMutation({
    mutationFn: authApi.resendVerification,
    onSuccess: () => setResult('E-mail envoyé. Pensez à regarder dans les courriers indésirables.'),
    onError: (e) => setResult(parseApiError(e).message),
  });
  if (!user || user.emailVerified || hidden) return null;

  const hide = () => {
    try {
      sessionStorage.setItem(KEY, '1');
    } catch {
      // Private mode: hide for this page only
    }
    setHidden(true);
  };

  return (
    <Alert
      severity="info"
      onClose={hide}
      sx={{ mb: 3 }}
      data-testid="verify-banner"
      action={
        !result && (
          <Button color="inherit" size="small" onClick={() => resend.mutate()} disabled={resend.isPending}>
            Renvoyer
          </Button>
        )
      }
    >
      {result ?? (
        <>
          Confirmez votre adresse e-mail : un lien a été envoyé à <strong>{user.email}</strong>.
        </>
      )}
    </Alert>
  );
}

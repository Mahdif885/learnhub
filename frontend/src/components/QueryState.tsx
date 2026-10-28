import { Alert, Box, Button, CircularProgress } from '@mui/material';
import { parseApiError } from '../api/client';

/** Centered spinner for a loading page or section. */
export function Loading({ label = 'Chargement' }: { label?: string }) {
  return (
    <Box sx={{ display: 'grid', placeItems: 'center', py: 8 }}>
      <CircularProgress aria-label={label} />
    </Box>
  );
}

/** Error box with the API message and an optional retry button. */
export function ErrorState({ error, onRetry }: { error: unknown; onRetry?: () => void }) {
  return (
    <Alert
      severity="error"
      action={
        onRetry && (
          <Button color="inherit" size="small" onClick={onRetry}>
            Réessayer
          </Button>
        )
      }
    >
      {parseApiError(error).message}
    </Alert>
  );
}

import { Chip } from '@mui/material';
import type { AttemptSummary } from '../../types/quiz';

/** Outcome of an attempt, always as words (never color alone). */
export function ResultChip({ attempt }: { attempt: AttemptSummary }) {
  if (attempt.status === 'IN_PROGRESS') return <Chip size="small" label="En cours" variant="outlined" />;
  if (attempt.status === 'EXPIRED') return <Chip size="small" label="Temps écoulé" color="warning" variant="outlined" />;
  return attempt.passed ? (
    <Chip size="small" label="Réussi" color="success" data-testid="result-passed" />
  ) : (
    <Chip size="small" label="Non réussi" variant="outlined" />
  );
}

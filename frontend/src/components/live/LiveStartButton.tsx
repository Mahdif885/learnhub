import CastForEducationOutlined from '@mui/icons-material/CastForEducationOutlined';
import { Button } from '@mui/material';
import { useMutation } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { parseApiError } from '../../api/client';
import { liveApi } from '../../api/live';

/** Starts a live classroom session of this quiz and opens the screen to project. */
export function LiveStartButton({ quizId }: { quizId: number }) {
  const navigate = useNavigate();
  const start = useMutation({
    mutationFn: () => liveApi.start(quizId),
    onSuccess: (session) => navigate(`/studio/live/${session.code}`),
  });
  return (
    <Button
      startIcon={<CastForEducationOutlined />}
      onClick={() => start.mutate()}
      disabled={start.isPending}
      color={start.isError ? 'error' : 'primary'}
      title={start.isError ? parseApiError(start.error).message : 'Les participants répondent depuis leur téléphone, sans compte'}
      data-testid="live-launch"
    >
      {start.isError ? 'Échec, réessayer' : 'Lancer en classe'}
    </Button>
  );
}

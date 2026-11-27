import AutoAwesome from '@mui/icons-material/AutoAwesome';
import Close from '@mui/icons-material/Close';
import DeleteOutlined from '@mui/icons-material/DeleteOutlined';
import Send from '@mui/icons-material/Send';
import {
  Alert,
  Box,
  Button,
  Chip,
  Drawer,
  Fab,
  IconButton,
  Stack,
  TextField,
  Tooltip,
  Typography,
} from '@mui/material';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useEffect, useRef, useState } from 'react';
import { parseApiError } from '../../api/client';
import { tutorApi } from '../../api/tutor';
import { useRealtime, useSubscription } from '../../realtime/RealtimeProvider';
import { tokens } from '../../theme/theme';
import type { TutorMessage, TutorStreamEvent } from '../../types/tutor';
import { ConfirmDialog } from '../editor/ConfirmDialog';
import { TutorMarkdown } from './TutorMarkdown';

const SUGGESTIONS = [
  'Explique-moi cette leçon plus simplement',
  'Donne-moi un exemple concret',
  'Pose-moi une question pour vérifier que j’ai compris',
];

/** Answer being written: pieces received so far, or the error that stopped it. */
interface Pending {
  question: string;
  replyId: string | null;
  text: string;
  error: string | null;
}

/**
 * "Tuteur IA" button and side panel of the lesson player. Hidden when the tutor is off or its model
 * is not running. The answer arrives word by word over the WebSocket (/user/queue/tutor).
 */
export function TutorLauncher({
  courseId,
  courseTitle,
  lessonId,
  lessonTitle,
}: {
  courseId: number;
  courseTitle: string;
  lessonId?: number;
  lessonTitle?: string;
}) {
  const [open, setOpen] = useState(false);
  const status = useQuery({ queryKey: ['tutor-status'], queryFn: tutorApi.status, staleTime: 30_000 });

  if (!status.data?.enabled) return null;
  return (
    <>
      <Fab
        variant="extended"
        color="primary"
        onClick={() => setOpen(true)}
        data-testid="tutor-open"
        sx={{ position: 'fixed', right: { xs: 16, sm: 24 }, bottom: { xs: 16, sm: 24 }, zIndex: (t) => t.zIndex.appBar - 1 }}
      >
        <AutoAwesome sx={{ mr: 1, color: tokens.saffron }} />
        Tuteur IA
      </Fab>
      <Drawer
        anchor="right"
        open={open}
        onClose={() => setOpen(false)}
        slotProps={{ paper: { sx: { width: { xs: '100%', sm: 460 } }, 'aria-label': 'Tuteur IA' } }}
      >
        <TutorChat
          courseId={courseId}
          courseTitle={courseTitle}
          lessonId={lessonId}
          lessonTitle={lessonTitle}
          maxLength={status.data.maxQuestionLength}
          modelLabel={status.data.provider === 'ollama' ? `modèle local ${status.data.model}` : status.data.model}
          onClose={() => setOpen(false)}
        />
      </Drawer>
    </>
  );
}

function TutorChat({
  courseId,
  courseTitle,
  lessonId,
  lessonTitle,
  maxLength,
  modelLabel,
  onClose,
}: {
  courseId: number;
  courseTitle: string;
  lessonId?: number;
  lessonTitle?: string;
  maxLength: number;
  modelLabel: string;
  onClose: () => void;
}) {
  const queryClient = useQueryClient();
  const { state: connection } = useRealtime();
  const historyKey = ['tutor-messages', courseId];
  const history = useQuery({ queryKey: historyKey, queryFn: () => tutorApi.messages(courseId) });
  const [question, setQuestion] = useState('');
  const [pending, setPending] = useState<Pending | null>(null);
  const [askError, setAskError] = useState<string | null>(null);
  const [confirmClear, setConfirmClear] = useState(false);
  // Pieces can arrive before the POST answer gives the reply id: keep them until then
  const early = useRef(new Map<string, TutorStreamEvent[]>());
  const pendingRef = useRef<Pending | null>(null);
  useEffect(() => {
    pendingRef.current = pending;
  }, [pending]);
  const scroller = useRef<HTMLDivElement>(null);

  const apply = (event: TutorStreamEvent) => {
    if (event.type === 'DELTA') {
      setPending((p) => (p ? { ...p, text: p.text + (event.text ?? '') } : p));
    } else if (event.type === 'DONE' && event.message) {
      const message = event.message;
      queryClient.setQueryData<TutorMessage[]>(historyKey, (old) => [...(old ?? []), message]);
      setPending(null);
    } else if (event.type === 'ERROR') {
      setPending((p) => (p ? { ...p, error: event.text ?? 'Le tuteur IA a rencontré une erreur.' } : p));
    }
  };

  useSubscription<TutorStreamEvent>('/user/queue/tutor', (event) => {
    if (event.courseId !== courseId) return;
    const current = pendingRef.current;
    if (current?.replyId === event.replyId) {
      apply(event);
    } else {
      const list = early.current.get(event.replyId) ?? [];
      early.current.set(event.replyId, [...list, event]);
    }
  });

  const ask = useMutation({
    mutationFn: (text: string) => tutorApi.ask(courseId, text, lessonId),
    onMutate: (text) => {
      setAskError(null);
      setPending({ question: text, replyId: null, text: '', error: null });
    },
    onSuccess: (accepted) => {
      queryClient.setQueryData<TutorMessage[]>(historyKey, (old) => [...(old ?? []), accepted.question]);
      setPending((p) => (p ? { ...p, replyId: accepted.replyId } : p));
      const buffered = early.current.get(accepted.replyId) ?? [];
      early.current.delete(accepted.replyId);
      buffered.forEach(apply);
    },
    onError: (e, text) => {
      setPending(null);
      setQuestion(text);
      setAskError(parseApiError(e).message);
    },
  });

  const clear = useMutation({
    mutationFn: () => tutorApi.clear(courseId),
    onSuccess: () => {
      setConfirmClear(false);
      setPending(null);
      queryClient.setQueryData<TutorMessage[]>(historyKey, []);
    },
    onError: (e) => {
      setConfirmClear(false);
      setAskError(parseApiError(e).message);
    },
  });

  // Without the WebSocket the pieces are lost: fall back to the saved conversation after a while
  useEffect(() => {
    if (!pending?.replyId || pending.error) return;
    const timer = setTimeout(async () => {
      await queryClient.invalidateQueries({ queryKey: historyKey });
      setPending((p) => (p && !p.error ? null : p));
    }, 180_000);
    return () => clearTimeout(timer);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [pending?.replyId, pending?.error]);

  // Follow the answer as it is written
  useEffect(() => {
    scroller.current?.scrollTo({ top: scroller.current.scrollHeight });
  }, [history.data?.length, pending?.text, pending?.error]);

  const send = (text: string) => {
    const trimmed = text.trim();
    if (!trimmed || ask.isPending || (pending && !pending.error)) return;
    setQuestion('');
    ask.mutate(trimmed);
  };

  const busy = ask.isPending || (pending !== null && pending.error === null);
  const messages = history.data ?? [];
  // Until the server confirms the question, it is not in the saved conversation yet
  const showQuestion = pending !== null && pending.replyId === null;

  return (
    <Box sx={{ display: 'flex', flexDirection: 'column', height: '100%' }}>
      <Stack direction="row" spacing={1} sx={{ alignItems: 'center', px: 2, py: 1.5, borderBottom: 1, borderColor: 'divider' }}>
        <AutoAwesome sx={{ color: tokens.saffron }} />
        <Box sx={{ flex: 1, minWidth: 0 }}>
          <Typography variant="h5" component="h2">
            Tuteur IA
          </Typography>
          <Typography variant="body2" color="text.secondary" noWrap>
            {courseTitle}
          </Typography>
        </Box>
        <Tooltip title="Effacer la conversation">
          <span>
            <IconButton
              aria-label="Effacer la conversation"
              disabled={messages.length === 0 || busy}
              onClick={() => setConfirmClear(true)}
            >
              <DeleteOutlined />
            </IconButton>
          </span>
        </Tooltip>
        <IconButton aria-label="Fermer le tuteur" onClick={onClose}>
          <Close />
        </IconButton>
      </Stack>

      <Box
        ref={scroller}
        role="log"
        aria-live="polite"
        aria-busy={busy}
        aria-label="Conversation avec le tuteur"
        data-testid="tutor-log"
        sx={{ flex: 1, overflowY: 'auto', px: 2, py: 2, display: 'flex', flexDirection: 'column', gap: 1.5 }}
      >
        {messages.length === 0 && !pending && (
          <Box sx={{ my: 'auto' }}>
            <Typography sx={{ mb: 0.5, fontWeight: 600 }}>Une question sur le cours ?</Typography>
            <Typography color="text.secondary" sx={{ mb: 2 }}>
              Le tuteur répond à partir du contenu de « {courseTitle} »{lessonTitle ? `, en partant de la leçon « ${lessonTitle} »` : ''}.
            </Typography>
            <Stack spacing={1} sx={{ alignItems: 'flex-start' }}>
              {SUGGESTIONS.map((s) => (
                <Chip key={s} label={s} variant="outlined" onClick={() => send(s)} sx={{ height: 'auto', py: 0.75, '& .MuiChip-label': { whiteSpace: 'normal' } }} />
              ))}
            </Stack>
          </Box>
        )}

        {messages.map((m) => (
          <Bubble key={m.id} message={m} />
        ))}

        {pending && (
          <>
            {showQuestion && <Bubble message={{ role: 'USER', content: pending.question }} />}
            {pending.error ? (
              <Alert
                severity="warning"
                action={
                  <Button color="inherit" size="small" onClick={() => {
                    const q = pending.question;
                    setPending(null);
                    send(q);
                  }}>
                    Réessayer
                  </Button>
                }
              >
                {pending.error}
              </Alert>
            ) : (
              <Bubble message={{ role: 'ASSISTANT', content: pending.text }} writing />
            )}
          </>
        )}
      </Box>

      <Box
        component="form"
        onSubmit={(e) => {
          e.preventDefault();
          send(question);
        }}
        sx={{ borderTop: 1, borderColor: 'divider', p: 2 }}
      >
        {askError && (
          <Alert severity="error" sx={{ mb: 1.5 }} onClose={() => setAskError(null)}>
            {askError}
          </Alert>
        )}
        {connection === 'disconnected' && (
          <Alert severity="info" sx={{ mb: 1.5 }}>
            Connexion temps réel interrompue : la réponse s'affichera une fois complète.
          </Alert>
        )}
        <Stack direction="row" spacing={1} sx={{ alignItems: 'flex-end' }}>
          <TextField
            multiline
            maxRows={5}
            size="small"
            placeholder="Posez votre question…"
            value={question}
            onChange={(e) => setQuestion(e.target.value)}
            onKeyDown={(e) => {
              if (e.key === 'Enter' && !e.shiftKey) {
                e.preventDefault();
                send(question);
              }
            }}
            slotProps={{ htmlInput: { maxLength, 'aria-label': 'Votre question au tuteur', 'data-testid': 'tutor-input' } }}
          />
          <IconButton
            type="submit"
            color="primary"
            aria-label="Envoyer"
            disabled={!question.trim() || busy}
            data-testid="tutor-send"
            sx={{ mb: 0.25 }}
          >
            <Send />
          </IconButton>
        </Stack>
        <Typography variant="body2" color="text.secondary" sx={{ mt: 1, fontSize: '0.78rem' }}>
          Réponses générées par IA ({modelLabel}) : elles peuvent contenir des erreurs. Vérifiez avec le cours. Le tuteur est
          indisponible pendant les quiz.
        </Typography>
      </Box>

      <ConfirmDialog
        open={confirmClear}
        title="Effacer la conversation ?"
        message="Toutes vos questions et les réponses du tuteur pour ce cours seront supprimées."
        confirmLabel="Effacer"
        pending={clear.isPending}
        onConfirm={() => clear.mutate()}
        onClose={() => setConfirmClear(false)}
      />
    </Box>
  );
}

function Bubble({ message, writing = false }: { message: Pick<TutorMessage, 'role' | 'content'>; writing?: boolean }) {
  const mine = message.role === 'USER';
  return (
    <Box
      data-testid={mine ? 'tutor-question' : 'tutor-answer'}
      sx={{
        alignSelf: mine ? 'flex-end' : 'stretch',
        maxWidth: mine ? '85%' : '100%',
        px: 1.75,
        py: 1.25,
        borderRadius: '14px',
        bgcolor: mine ? 'primary.main' : 'background.default',
        color: mine ? 'primary.contrastText' : 'text.primary',
        border: mine ? 0 : 1,
        borderColor: 'divider',
      }}
    >
      {mine ? (
        <Typography sx={{ whiteSpace: 'pre-wrap', overflowWrap: 'anywhere' }}>{message.content}</Typography>
      ) : message.content ? (
        <TutorMarkdown text={message.content} />
      ) : null}
      {writing && (
        <Typography variant="body2" color="text.secondary" sx={{ mt: message.content ? 0.5 : 0 }} aria-hidden>
          {message.content ? '…' : 'Le tuteur réfléchit…'}
        </Typography>
      )}
    </Box>
  );
}

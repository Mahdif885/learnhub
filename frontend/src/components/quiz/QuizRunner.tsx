import ChevronLeft from '@mui/icons-material/ChevronLeft';
import ChevronRight from '@mui/icons-material/ChevronRight';
import TimerOutlined from '@mui/icons-material/TimerOutlined';
import {
  Alert,
  Box,
  Button,
  ButtonBase,
  Checkbox,
  Dialog,
  DialogActions,
  DialogContent,
  DialogContentText,
  DialogTitle,
  FormControlLabel,
  Paper,
  Radio,
  Stack,
  Typography,
} from '@mui/material';
import { useMutation } from '@tanstack/react-query';
import { useCallback, useEffect, useRef, useState } from 'react';
import { parseApiError } from '../../api/client';
import { quizApi } from '../../api/quizzes';
import { formatClock, formatPoints, plural, QUESTION_TYPE_LABELS } from '../../lib/format';
import type { Attempt, AttemptResult } from '../../types/quiz';

type Answers = Record<number, number[]>;

const storageKey = (attemptId: number) => `learnhub.attempt.${attemptId}`;

/** Answers survive a page reload while the attempt runs (per browser, best effort). */
function loadAnswers(attemptId: number): Answers {
  try {
    const raw = sessionStorage.getItem(storageKey(attemptId));
    return raw ? (JSON.parse(raw) as Answers) : {};
  } catch {
    return {};
  }
}
function saveAnswers(attemptId: number, answers: Answers) {
  try {
    sessionStorage.setItem(storageKey(attemptId), JSON.stringify(answers));
  } catch {
    /* storage unavailable: answers stay in memory */
  }
}
function clearAnswers(attemptId: number) {
  try {
    sessionStorage.removeItem(storageKey(attemptId));
  } catch {
    /* ignore */
  }
}

/** Seconds left, computed against the server clock so a wrong computer clock does not cheat or penalize. */
function useCountdown(deadline: string | null, serverTime: string) {
  // Offset between the server clock and this computer, measured once when the attempt is loaded.
  const [offset] = useState(() => new Date(serverTime).getTime() - Date.now());
  const remaining = useCallback(
    (now: number) => (deadline ? Math.max(0, (new Date(deadline).getTime() - (now + offset)) / 1000) : null),
    [deadline, offset],
  );
  const [left, setLeft] = useState<number | null>(() => remaining(Date.now()));
  useEffect(() => {
    if (!deadline) return;
    const timer = setInterval(() => setLeft(remaining(Date.now())), 500);
    return () => clearInterval(timer);
  }, [deadline, remaining]);
  return left;
}

/** One question at a time, a navigator to jump around, a timer when the quiz has a limit. */
export function QuizRunner({ attempt, onFinished }: { attempt: Attempt; onFinished: (result: AttemptResult) => void }) {
  const [answers, setAnswers] = useState<Answers>(() => loadAnswers(attempt.id));
  const [index, setIndex] = useState(0);
  const [confirming, setConfirming] = useState(false);
  const left = useCountdown(attempt.deadline, attempt.serverTime);
  const autoSubmitted = useRef(false);

  const submit = useMutation({
    mutationFn: () => quizApi.submit(attempt.id, answers),
    onSuccess: (result) => {
      clearAnswers(attempt.id);
      onFinished(result);
    },
  });

  // Time is up: send what has been answered.
  useEffect(() => {
    if (left === 0 && !autoSubmitted.current && !submit.isPending) {
      autoSubmitted.current = true;
      submit.mutate();
    }
  }, [left, submit]);

  const question = attempt.questions[index]!;
  const selected = answers[question.id] ?? [];
  const answeredCount = attempt.questions.filter((q) => (answers[q.id] ?? []).length > 0).length;
  const unanswered = attempt.questions.length - answeredCount;
  const multiple = question.type === 'MULTIPLE_CHOICE';
  const lowTime = left !== null && left < 60;

  const choose = (choiceId: number) => {
    const current = answers[question.id] ?? [];
    const next = multiple
      ? current.includes(choiceId)
        ? current.filter((id) => id !== choiceId)
        : [...current, choiceId]
      : [choiceId];
    const updated = { ...answers, [question.id]: next };
    setAnswers(updated);
    saveAnswers(attempt.id, updated);
  };

  return (
    <Box>
      <Stack
        direction="row"
        spacing={2}
        sx={{
          mb: 3,
          py: 1.5,
          alignItems: 'center',
          justifyContent: 'space-between',
          position: 'sticky',
          top: 64,
          zIndex: 1,
          bgcolor: 'background.default',
          borderBottom: 1,
          borderColor: 'divider',
        }}
      >
        <Typography color="text.secondary">
          Tentative {attempt.attemptNumber}, {answeredCount} {answeredCount > 1 ? 'réponses' : 'réponse'} sur{' '}
          {plural(attempt.questions.length, 'question')}
        </Typography>
        {left !== null && (
          <Stack
            direction="row"
            spacing={0.75}
            role="timer"
            aria-label={`Temps restant : ${formatClock(left)}`}
            data-testid="quiz-timer"
            sx={{ alignItems: 'center', color: lowTime ? 'error.main' : 'text.primary', fontWeight: 600 }}
          >
            <TimerOutlined fontSize="small" />
            <Typography component="span" sx={{ fontWeight: 700, fontVariantNumeric: 'tabular-nums', fontSize: '1.1rem' }}>
              {formatClock(left)}
            </Typography>
          </Stack>
        )}
      </Stack>

      {lowTime && left! > 0 && (
        <Alert severity="warning" sx={{ mb: 2 }}>
          Moins d'une minute : vos réponses seront envoyées automatiquement à la fin du temps.
        </Alert>
      )}

      <Box component="nav" aria-label="Questions" sx={{ display: 'flex', flexWrap: 'wrap', gap: 1, mb: 3 }}>
        {attempt.questions.map((q, i) => {
          const done = (answers[q.id] ?? []).length > 0;
          const current = i === index;
          return (
            <ButtonBase
              key={q.id}
              onClick={() => setIndex(i)}
              aria-current={current ? 'step' : undefined}
              aria-label={`Question ${i + 1}${done ? ', répondue' : ''}`}
              sx={{
                width: 36,
                height: 36,
                borderRadius: 2,
                fontWeight: 600,
                border: 2,
                borderColor: current ? 'primary.main' : done ? 'primary.main' : 'divider',
                bgcolor: done ? 'primary.main' : 'transparent',
                color: done ? 'primary.contrastText' : 'text.primary',
                outline: current ? '3px solid' : 'none',
                outlineColor: 'action.selected',
              }}
            >
              {i + 1}
            </ButtonBase>
          );
        })}
      </Box>

      <Paper variant="outlined" sx={{ p: { xs: 2, sm: 3 } }}>
        <Typography variant="body2" color="text.secondary" sx={{ mb: 1 }}>
          Question {index + 1} sur {attempt.questions.length}, {QUESTION_TYPE_LABELS[question.type].toLowerCase()},{' '}
          {formatPoints(question.points)} point{question.points > 1 ? 's' : ''}
        </Typography>
        <Typography variant="h4" component="h2" id={`q-${question.id}`} sx={{ mb: 1, whiteSpace: 'pre-line' }} data-testid="question">
          {question.text}
        </Typography>
        {multiple && (
          <Typography color="text.secondary" sx={{ mb: 1 }}>
            Plusieurs réponses possibles : cochez toutes les bonnes.
          </Typography>
        )}
        <Stack role={multiple ? 'group' : 'radiogroup'} aria-labelledby={`q-${question.id}`} spacing={1} sx={{ mt: 2 }}>
          {question.choices.map((c) => {
            const checked = selected.includes(c.id);
            return (
              <FormControlLabel
                key={c.id}
                data-testid="choice"
                control={multiple ? <Checkbox checked={checked} onChange={() => choose(c.id)} /> : <Radio checked={checked} onChange={() => choose(c.id)} />}
                label={c.text}
                sx={{
                  m: 0,
                  px: 1,
                  py: 0.5,
                  borderRadius: 2,
                  border: 1,
                  borderColor: checked ? 'primary.main' : 'divider',
                  bgcolor: checked ? 'action.selected' : 'transparent',
                }}
              />
            );
          })}
        </Stack>
      </Paper>

      {submit.isError && (
        <Alert severity="error" sx={{ mt: 2 }}>
          {parseApiError(submit.error).message}
        </Alert>
      )}

      <Stack direction="row" spacing={2} sx={{ mt: 3, justifyContent: 'space-between', flexWrap: 'wrap', rowGap: 1 }}>
        <Button startIcon={<ChevronLeft />} disabled={index === 0} onClick={() => setIndex(index - 1)}>
          Précédente
        </Button>
        <Stack direction="row" spacing={2}>
          {index < attempt.questions.length - 1 && (
            <Button variant="outlined" endIcon={<ChevronRight />} onClick={() => setIndex(index + 1)} data-testid="next-question">
              Suivante
            </Button>
          )}
          <Button variant="contained" disabled={submit.isPending} onClick={() => setConfirming(true)} data-testid="finish-quiz">
            {submit.isPending ? 'Correction…' : 'Terminer et envoyer'}
          </Button>
        </Stack>
      </Stack>

      <Dialog open={confirming} onClose={() => setConfirming(false)} maxWidth="xs" fullWidth>
        <DialogTitle>Envoyer vos réponses ?</DialogTitle>
        <DialogContent>
          <DialogContentText>
            {unanswered > 0
              ? `${plural(unanswered, 'question')} sans réponse ${unanswered > 1 ? 'compteront' : 'comptera'} 0 point. Vous ne pourrez plus modifier vos réponses.`
              : 'Toutes les questions ont une réponse. Vous ne pourrez plus les modifier.'}
          </DialogContentText>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setConfirming(false)}>Continuer le quiz</Button>
          <Button
            variant="contained"
            data-testid="confirm-submit"
            onClick={() => {
              setConfirming(false);
              submit.mutate();
            }}
          >
            Envoyer mes réponses
          </Button>
        </DialogActions>
      </Dialog>
    </Box>
  );
}

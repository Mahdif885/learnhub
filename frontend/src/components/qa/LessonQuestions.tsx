import CheckCircle from '@mui/icons-material/CheckCircle';
import ChatBubbleOutline from '@mui/icons-material/ChatBubbleOutlineOutlined';
import ExpandMore from '@mui/icons-material/ExpandMore';
import Search from '@mui/icons-material/Search';
import ThumbUpAltOutlined from '@mui/icons-material/ThumbUpAltOutlined';
import ThumbUpAlt from '@mui/icons-material/ThumbUpAlt';
import {
  Alert,
  Avatar,
  Box,
  Button,
  ButtonBase,
  Chip,
  Collapse,
  InputAdornment,
  MenuItem,
  Paper,
  Stack,
  TextField,
  Typography,
} from '@mui/material';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useEffect, useMemo, useRef, useState, type FormEvent } from 'react';
import { useLocation } from 'react-router-dom';
import { parseApiError } from '../../api/client';
import { qaApi } from '../../api/qa';
import { visuallyHidden } from '../../lib/a11y';
import { formatDateTime, formatRelative, plural } from '../../lib/format';
import { useSubscription } from '../../realtime/RealtimeProvider';
import { tokens } from '../../theme/theme';
import type { Answer, QaAuthor, QaEvent, Question } from '../../types/qa';
import { RichText } from '../content/RichText';
import { ConfirmDialog } from '../editor/ConfirmDialog';
import { ErrorState, Loading } from '../QueryState';

type Sort = 'recent' | 'votes';

const solvedChipSx = { bgcolor: tokens.saffron, color: '#1f1a00', '& .MuiChip-icon': { color: 'inherit' } };

/**
 * Questions and answers under a lesson. Updated live: the server announces each change on the lesson's
 * topic and the list is reloaded through the API.
 */
export function LessonQuestions({ lessonId, embedded = false }: { lessonId: number; embedded?: boolean }) {
  const queryClient = useQueryClient();
  const location = useLocation();
  const [sort, setSort] = useState<Sort>('recent');
  const [search, setSearch] = useState('');
  const [asking, setAsking] = useState(false);
  const [announcement, setAnnouncement] = useState('');
  // Deep link from a notification: #question-12 opens that question
  const linked = /^#question-(\d+)$/.exec(location.hash)?.[1];
  const [open, setOpen] = useState<Set<number>>(() => new Set(linked ? [Number(linked)] : []));
  const questions = useQuery({ queryKey: ['questions', lessonId, sort], queryFn: () => qaApi.list(lessonId, sort) });

  const lastOwnAction = useRef(0);
  useSubscription<QaEvent>(`/topic/lessons/${lessonId}/questions`, (event) => {
    void queryClient.invalidateQueries({ queryKey: ['questions', lessonId] });
    // Announce other people's posts to screen readers, not the echo of our own
    if (Date.now() - lastOwnAction.current > 2000) {
      if (event.type === 'QUESTION_CREATED') setAnnouncement('Nouvelle question publiée');
      if (event.type === 'ANSWER_CREATED') setAnnouncement('Nouvelle réponse publiée');
    }
  });
  const refresh = () => {
    lastOwnAction.current = Date.now();
    return queryClient.invalidateQueries({ queryKey: ['questions', lessonId] });
  };

  useEffect(() => {
    if (!linked || !questions.data) return;
    document.getElementById(`question-${linked}`)?.scrollIntoView({ block: 'start' });
  }, [linked, questions.data]);

  const items = useMemo(() => {
    const all = questions.data?.items ?? [];
    const q = search.trim().toLowerCase();
    if (!q) return all;
    return all.filter((item) =>
      [item.title, item.body, ...item.answers.map((a) => a.body)].some((text) => text.toLowerCase().includes(q)),
    );
  }, [questions.data, search]);

  const toggle = (id: number) =>
    setOpen((current) => {
      const next = new Set(current);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });

  return (
    <Box component="section" aria-labelledby="qa-title" sx={{ mt: embedded ? 0 : 5 }} data-testid="lesson-qa">
      <Stack direction="row" spacing={2} sx={{ alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: 1.5, mb: 2 }}>
        <Typography variant={embedded ? 'h5' : 'h4'} component="h2" id="qa-title">
          Questions et réponses
          {questions.data && (
            <Typography component="span" color="text.secondary" sx={{ ml: 1, fontSize: '0.7em', fontWeight: 500 }}>
              {questions.data.items.length}
            </Typography>
          )}
        </Typography>
        {questions.data?.canAsk && !asking && (
          <Button variant="contained" onClick={() => setAsking(true)} data-testid="ask-question">
            Poser une question
          </Button>
        )}
      </Stack>
      <Box aria-live="polite" sx={visuallyHidden}>
        {announcement}
      </Box>

      {asking && (
        <AskForm
          lessonId={lessonId}
          onDone={async (created) => {
            setAsking(false);
            if (created) {
              setOpen((current) => new Set(current).add(created));
              await refresh();
            }
          }}
        />
      )}

      {questions.isLoading && <Loading label="Chargement des questions" />}
      {questions.isError && <ErrorState error={questions.error} onRetry={() => questions.refetch()} />}

      {questions.data && questions.data.items.length > 0 && (
        <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 220px' }, gap: 1.5, mb: 2 }}>
          <TextField
            size="small"
            label="Rechercher dans les questions"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            slotProps={{
              input: {
                startAdornment: (
                  <InputAdornment position="start">
                    <Search fontSize="small" />
                  </InputAdornment>
                ),
              },
            }}
          />
          <TextField select size="small" label="Trier" value={sort} onChange={(e) => setSort(e.target.value as Sort)}>
            <MenuItem value="recent">Les plus récentes</MenuItem>
            <MenuItem value="votes">Les plus demandées</MenuItem>
          </TextField>
        </Box>
      )}

      {questions.data && questions.data.items.length === 0 && !asking && (
        <Paper variant="outlined" sx={{ p: 3, textAlign: 'center' }}>
          <ChatBubbleOutline sx={{ color: 'text.secondary', mb: 1 }} />
          <Typography sx={{ fontWeight: 600 }}>Aucune question sur cette leçon pour le moment.</Typography>
          <Typography color="text.secondary">
            {questions.data.canAsk
              ? 'Un point pas clair ? Posez votre question : le formateur et les autres apprenants peuvent vous répondre.'
              : 'Inscrivez-vous au cours pour poser une question.'}
          </Typography>
        </Paper>
      )}
      {questions.data && questions.data.items.length > 0 && items.length === 0 && (
        <Typography color="text.secondary">Aucune question ne correspond à « {search.trim()} ».</Typography>
      )}

      <Stack component="ul" spacing={1.5} sx={{ listStyle: 'none', m: 0, p: 0 }} data-testid="question-list">
        {items.map((question) => (
          <QuestionItem
            key={question.id}
            question={question}
            open={open.has(question.id)}
            onToggle={() => toggle(question.id)}
            canAnswer={questions.data!.canAsk}
            onChanged={refresh}
          />
        ))}
      </Stack>
    </Box>
  );
}

function AskForm({ lessonId, onDone }: { lessonId: number; onDone: (createdId?: number) => void }) {
  const [title, setTitle] = useState('');
  const [body, setBody] = useState('');
  const [error, setError] = useState<string | null>(null);
  const ask = useMutation({
    mutationFn: () => qaApi.ask(lessonId, title.trim(), body.trim()),
    onSuccess: (created) => onDone(created.id),
    onError: (e) => setError(parseApiError(e).message),
  });
  const submit = (e: FormEvent) => {
    e.preventDefault();
    if (title.trim() && body.trim()) ask.mutate();
  };
  return (
    <Paper variant="outlined" component="form" onSubmit={submit} sx={{ p: 2.5, mb: 2.5 }} aria-label="Nouvelle question">
      <Stack spacing={2}>
        <TextField
          label="Votre question en une phrase"
          value={title}
          onChange={(e) => setTitle(e.target.value)}
          required
          autoFocus
          slotProps={{ htmlInput: { maxLength: 200, 'data-testid': 'question-title' } }}
        />
        <TextField
          label="Détails"
          value={body}
          onChange={(e) => setBody(e.target.value)}
          required
          multiline
          minRows={3}
          helperText="Ce que vous avez essayé, où vous bloquez. Le code entre ``` est mis en forme."
          slotProps={{ htmlInput: { maxLength: 4000, 'data-testid': 'question-body' } }}
        />
        {error && <Alert severity="error">{error}</Alert>}
        <Stack direction="row" spacing={1}>
          <Button type="submit" variant="contained" disabled={!title.trim() || !body.trim() || ask.isPending} data-testid="question-submit">
            Publier la question
          </Button>
          <Button onClick={() => onDone()}>Annuler</Button>
        </Stack>
      </Stack>
    </Paper>
  );
}

function QuestionItem({
  question,
  open,
  onToggle,
  canAnswer,
  onChanged,
}: {
  question: Question;
  open: boolean;
  onToggle: () => void;
  canAnswer: boolean;
  onChanged: () => Promise<unknown>;
}) {
  const [confirm, setConfirm] = useState(false);
  const vote = useMutation({ mutationFn: () => qaApi.vote(question.id), onSuccess: onChanged });
  const remove = useMutation({ mutationFn: () => qaApi.removeQuestion(question.id), onSuccess: onChanged });
  const answers = [...question.answers].sort((a, b) => Number(b.accepted) - Number(a.accepted));
  const panelId = `question-panel-${question.id}`;

  return (
    <Paper
      component="li"
      variant="outlined"
      id={`question-${question.id}`}
      data-testid="question"
      sx={{ scrollMarginTop: 96, borderColor: question.resolved ? tokens.saffron : 'divider', overflow: 'hidden' }}
    >
      <Box sx={{ display: 'flex', gap: 1.5, p: { xs: 1.5, sm: 2 } }}>
        <AuthorAvatar author={question.author} />
        <Box sx={{ flex: 1, minWidth: 0 }}>
          <Typography component="h3" sx={{ m: 0 }}>
            <ButtonBase
              onClick={onToggle}
              aria-expanded={open}
              aria-controls={panelId}
              sx={{ display: 'flex', width: '100%', justifyContent: 'space-between', textAlign: 'left', gap: 1, borderRadius: 1, font: 'inherit' }}
            >
              <Box component="span" sx={{ fontWeight: 600, fontSize: '1.02rem', overflowWrap: 'anywhere' }}>
                {question.title}
              </Box>
              <ExpandMore aria-hidden sx={{ transition: 'transform .2s', transform: open ? 'rotate(180deg)' : 'none', color: 'text.secondary' }} />
            </ButtonBase>
          </Typography>
          <Stack direction="row" spacing={1} useFlexGap sx={{ alignItems: 'center', flexWrap: 'wrap', mt: 0.5 }}>
            <AuthorName author={question.author} />
            <Typography variant="body2" color="text.secondary" title={formatDateTime(question.createdAt)}>
              {formatRelative(question.createdAt)}
            </Typography>
            <Typography variant="body2" color="text.secondary">
              · {plural(question.answers.length, 'réponse')}
            </Typography>
            {question.resolved && <Chip size="small" icon={<CheckCircle />} label="Résolue" sx={solvedChipSx} />}
            {question.answeredByTrainer && !question.resolved && (
              <Chip size="small" color="primary" variant="outlined" label="Réponse du formateur" />
            )}
          </Stack>
        </Box>
      </Box>

      <Collapse in={open} id={panelId} unmountOnExit>
        <Box sx={{ px: { xs: 1.5, sm: 2 }, pb: 2, pl: { xs: 1.5, sm: 8 } }}>
          <RichText text={question.body} variant="chat" />
          <Stack direction="row" spacing={1} useFlexGap sx={{ mt: 1, flexWrap: 'wrap' }}>
            {!question.mine && canAnswer && (
              <Button
                size="small"
                variant={question.voted ? 'contained' : 'outlined'}
                startIcon={question.voted ? <ThumbUpAlt /> : <ThumbUpAltOutlined />}
                onClick={() => vote.mutate()}
                disabled={vote.isPending}
                aria-pressed={question.voted}
              >
                J'ai la même question{question.votes > 0 ? ` (${question.votes})` : ''}
              </Button>
            )}
            {(question.mine || !canAnswer) && question.votes > 0 && (
              <Typography variant="body2" color="text.secondary" sx={{ alignSelf: 'center' }}>
                {plural(question.votes, 'personne a', 'personnes ont')} la même question
              </Typography>
            )}
            {question.canDelete && (
              <Button size="small" color="error" onClick={() => setConfirm(true)}>
                Supprimer
              </Button>
            )}
          </Stack>

          {answers.length > 0 && (
            <Stack component="ul" spacing={1.25} sx={{ listStyle: 'none', p: 0, m: 0, mt: 2 }} aria-label="Réponses">
              {answers.map((answer) => (
                <AnswerItem key={answer.id} question={question} answer={answer} onChanged={onChanged} />
              ))}
            </Stack>
          )}
          {canAnswer && <AnswerForm questionId={question.id} onAnswered={onChanged} />}
        </Box>
      </Collapse>

      <ConfirmDialog
        open={confirm}
        title="Supprimer cette question ?"
        message="La question et toutes ses réponses seront supprimées."
        confirmLabel="Supprimer"
        pending={remove.isPending}
        onConfirm={() => remove.mutate()}
        onClose={() => setConfirm(false)}
      />
    </Paper>
  );
}

function AnswerItem({ question, answer, onChanged }: { question: Question; answer: Answer; onChanged: () => Promise<unknown> }) {
  const [confirm, setConfirm] = useState(false);
  const accept = useMutation({ mutationFn: () => qaApi.accept(question.id, answer.id), onSuccess: onChanged });
  const remove = useMutation({ mutationFn: () => qaApi.removeAnswer(question.id, answer.id), onSuccess: onChanged });
  const staff = answer.author.badge !== null;
  return (
    <Box
      component="li"
      data-testid="answer"
      sx={{
        display: 'flex',
        gap: 1.25,
        p: 1.5,
        borderRadius: 2,
        border: 1,
        borderColor: answer.accepted ? tokens.saffron : staff ? 'primary.main' : 'divider',
        bgcolor: staff ? 'action.hover' : 'transparent',
      }}
    >
      <AuthorAvatar author={answer.author} small />
      <Box sx={{ flex: 1, minWidth: 0 }}>
        <Stack direction="row" spacing={1} useFlexGap sx={{ alignItems: 'center', flexWrap: 'wrap' }}>
          <AuthorName author={answer.author} />
          <Typography variant="body2" color="text.secondary" title={formatDateTime(answer.createdAt)}>
            {formatRelative(answer.createdAt)}
          </Typography>
          {answer.accepted && <Chip size="small" icon={<CheckCircle />} label="Solution" sx={solvedChipSx} />}
        </Stack>
        <RichText text={answer.body} variant="chat" sx={{ mt: 0.5 }} />
        {(question.canAccept || answer.canDelete) && (
          <Stack direction="row" spacing={1} sx={{ mt: 0.5 }}>
            {question.canAccept && (
              <Button size="small" onClick={() => accept.mutate()} disabled={accept.isPending}>
                {answer.accepted ? 'Retirer la solution' : 'Marquer comme solution'}
              </Button>
            )}
            {answer.canDelete && (
              <Button size="small" color="error" onClick={() => setConfirm(true)}>
                Supprimer
              </Button>
            )}
          </Stack>
        )}
      </Box>
      <ConfirmDialog
        open={confirm}
        title="Supprimer cette réponse ?"
        message="La réponse sera retirée de la discussion."
        confirmLabel="Supprimer"
        pending={remove.isPending}
        onConfirm={() => remove.mutate()}
        onClose={() => setConfirm(false)}
      />
    </Box>
  );
}

function AnswerForm({ questionId, onAnswered }: { questionId: number; onAnswered: () => Promise<unknown> }) {
  const [body, setBody] = useState('');
  const [error, setError] = useState<string | null>(null);
  const send = useMutation({
    mutationFn: () => qaApi.answer(questionId, body.trim()),
    onSuccess: async () => {
      setBody('');
      setError(null);
      await onAnswered();
    },
    onError: (e) => setError(parseApiError(e).message),
  });
  return (
    <Box
      component="form"
      sx={{ mt: 1.5 }}
      onSubmit={(e) => {
        e.preventDefault();
        if (body.trim()) send.mutate();
      }}
    >
      <TextField
        label="Votre réponse"
        value={body}
        onChange={(e) => setBody(e.target.value)}
        multiline
        minRows={2}
        fullWidth
        size="small"
        slotProps={{ htmlInput: { maxLength: 4000, 'data-testid': 'answer-body' } }}
      />
      {error && (
        <Alert severity="error" sx={{ mt: 1 }}>
          {error}
        </Alert>
      )}
      <Button type="submit" size="small" variant="contained" sx={{ mt: 1 }} disabled={!body.trim() || send.isPending} data-testid="answer-submit">
        Répondre
      </Button>
    </Box>
  );
}

function AuthorAvatar({ author, small = false }: { author: QaAuthor; small?: boolean }) {
  const size = small ? 30 : 38;
  return (
    <Avatar
      aria-hidden
      sx={{
        width: size,
        height: size,
        fontSize: small ? '0.8rem' : '0.95rem',
        bgcolor: author.badge ? 'primary.main' : 'action.selected',
        color: author.badge ? 'primary.contrastText' : 'text.primary',
      }}
    >
      {author.name[0]}
    </Avatar>
  );
}

function AuthorName({ author }: { author: QaAuthor }) {
  return (
    <Stack direction="row" spacing={0.75} sx={{ alignItems: 'center' }}>
      <Typography variant="body2" sx={{ fontWeight: 600 }}>
        {author.name}
      </Typography>
      {author.badge && (
        <Chip
          size="small"
          label={author.badge === 'TRAINER' ? 'Formateur' : 'Équipe LearnHub'}
          color="primary"
          sx={{ height: 20, fontSize: '0.72rem' }}
        />
      )}
    </Stack>
  );
}

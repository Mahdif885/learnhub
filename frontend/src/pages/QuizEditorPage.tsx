import Add from '@mui/icons-material/Add';
import AutoAwesome from '@mui/icons-material/AutoAwesome';
import ArrowBack from '@mui/icons-material/ArrowBack';
import ArrowDownward from '@mui/icons-material/ArrowDownward';
import ArrowUpward from '@mui/icons-material/ArrowUpward';
import Close from '@mui/icons-material/Close';
import DeleteOutlined from '@mui/icons-material/DeleteOutlined';
import {
  Alert,
  Box,
  Button,
  Checkbox,
  FormControlLabel,
  IconButton,
  Link,
  MenuItem,
  Paper,
  Radio,
  Stack,
  Switch,
  TextField,
  Tooltip,
  Typography,
} from '@mui/material';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { Link as RouterLink, useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { parseApiError } from '../api/client';
import { trainerQuizApi } from '../api/quizzes';
import { tutorApi } from '../api/tutor';
import { LiveStartButton } from '../components/live/LiveStartButton';
import { QuizGeneratorDialog } from '../components/editor/QuizGeneratorDialog';
import { ConfirmDialog } from '../components/editor/ConfirmDialog';
import { ErrorState, Loading } from '../components/QueryState';
import { formatPoints, plural, QUESTION_TYPE_LABELS } from '../lib/format';
import type { QuestionPayload, QuestionType, QuizEditor, QuizPayload } from '../types/quiz';

/** Draft state of the form. `key` identifies rows in React before they have a database id. */
interface DraftChoice {
  key: string;
  id: number | null;
  text: string;
  correct: boolean;
}
interface DraftQuestion {
  key: string;
  id: number | null;
  text: string;
  type: QuestionType;
  points: string;
  explanation: string;
  choices: DraftChoice[];
}
interface Draft {
  title: string;
  description: string;
  timeLimitMinutes: string;
  maxAttempts: string;
  passingScore: string;
  shuffleQuestions: boolean;
  showCorrection: boolean;
  questions: DraftQuestion[];
}

let counter = 0;
const newKey = () => `k${++counter}`;

const choice = (text = '', correct = false): DraftChoice => ({ key: newKey(), id: null, text, correct });

const trueFalseChoices = () => [choice('Vrai', true), choice('Faux', false)];

const newQuestion = (type: QuestionType = 'SINGLE_CHOICE'): DraftQuestion => ({
  key: newKey(),
  id: null,
  text: '',
  type,
  points: '1',
  explanation: '',
  choices: type === 'TRUE_FALSE' ? trueFalseChoices() : [choice('', true), choice(), choice()],
});

/** A question proposed by the AI, as an editable draft. */
const fromPayload = (q: QuestionPayload): DraftQuestion => ({
  key: newKey(),
  id: null,
  text: q.text,
  type: q.type,
  points: String(q.points),
  explanation: q.explanation ?? '',
  choices: q.choices.map((c) => choice(c.text, c.correct)),
});

function toDraft(quiz?: QuizEditor): Draft {
  if (!quiz) {
    return {
      title: '',
      description: '',
      timeLimitMinutes: '',
      maxAttempts: '3',
      passingScore: '70',
      shuffleQuestions: false,
      showCorrection: true,
      questions: [newQuestion()],
    };
  }
  return {
    title: quiz.title,
    description: quiz.description ?? '',
    timeLimitMinutes: quiz.timeLimitSeconds ? String(Math.round(quiz.timeLimitSeconds / 60)) : '',
    maxAttempts: quiz.maxAttempts ? String(quiz.maxAttempts) : '',
    passingScore: String(quiz.passingScore),
    shuffleQuestions: quiz.shuffleQuestions,
    showCorrection: quiz.showCorrection,
    questions: quiz.questions.map((q) => ({
      key: newKey(),
      id: q.id,
      text: q.text,
      type: q.type,
      points: String(q.points),
      explanation: q.explanation ?? '',
      choices: q.choices.map((c) => ({ key: newKey(), id: c.id, text: c.text, correct: c.correct })),
    })),
  };
}

/** Same rules as the server, so mistakes show next to the field before saving. */
function validate(draft: Draft): { general: string[]; questions: Record<string, string> } {
  const general: string[] = [];
  const questions: Record<string, string> = {};
  if (!draft.title.trim()) general.push('Donnez un titre au quiz.');
  const passing = Number(draft.passingScore);
  if (!/^\d+$/.test(draft.passingScore) || passing > 100) general.push('Le seuil de réussite doit être entre 0 et 100 %.');
  if (draft.timeLimitMinutes && (!/^\d+$/.test(draft.timeLimitMinutes) || Number(draft.timeLimitMinutes) < 1 || Number(draft.timeLimitMinutes) > 240))
    general.push('La durée doit être entre 1 et 240 minutes, ou vide pour aucune limite.');
  if (draft.maxAttempts && (!/^\d+$/.test(draft.maxAttempts) || Number(draft.maxAttempts) < 1 || Number(draft.maxAttempts) > 100))
    general.push('Le nombre de tentatives doit être entre 1 et 100, ou vide pour illimité.');
  if (draft.questions.length === 0) general.push('Ajoutez au moins une question.');

  draft.questions.forEach((q) => {
    const correct = q.choices.filter((c) => c.correct).length;
    const points = Number(q.points.replace(',', '.'));
    let problem: string | undefined;
    if (!q.text.trim()) problem = "Rédigez l'énoncé de la question.";
    else if (q.choices.some((c) => !c.text.trim())) problem = 'Chaque réponse doit avoir un texte.';
    else if (q.choices.length < 2) problem = 'Proposez au moins deux réponses.';
    else if (new Set(q.choices.map((c) => c.text.trim().toLowerCase())).size !== q.choices.length) problem = 'Deux réponses sont identiques.';
    else if (q.type === 'MULTIPLE_CHOICE' && correct < 1) problem = 'Cochez au moins une bonne réponse.';
    else if (q.type !== 'MULTIPLE_CHOICE' && correct !== 1) problem = 'Choisissez la bonne réponse.';
    else if (!(points >= 0.5 && points <= 100)) problem = 'Les points doivent être entre 0,5 et 100.';
    if (problem) questions[q.key] = problem;
  });
  return { general, questions };
}

function toPayload(draft: Draft): QuizPayload {
  return {
    title: draft.title.trim(),
    description: draft.description.trim() || null,
    timeLimitSeconds: draft.timeLimitMinutes ? Number(draft.timeLimitMinutes) * 60 : null,
    maxAttempts: draft.maxAttempts ? Number(draft.maxAttempts) : null,
    passingScore: Number(draft.passingScore),
    shuffleQuestions: draft.shuffleQuestions,
    showCorrection: draft.showCorrection,
    questions: draft.questions.map((q) => ({
      id: q.id,
      text: q.text.trim(),
      type: q.type,
      points: Number(q.points.replace(',', '.')),
      explanation: q.explanation.trim() || null,
      choices: q.choices.map((c) => ({ id: c.id, text: c.text.trim(), correct: c.correct })),
    })),
  };
}

/**
 * Quiz editor. Routes: /studio/quizzes/:quizId to edit,
 * /studio/quizzes/new?module=ID&course=ID to create.
 */
export function QuizEditorPage() {
  const { quizId } = useParams();
  const [params] = useSearchParams();
  const editing = quizId !== undefined && quizId !== 'new';
  const id = Number(quizId);

  const quiz = useQuery({
    queryKey: ['trainer-quiz', id],
    queryFn: () => trainerQuizApi.get(id),
    enabled: editing,
    staleTime: 0,
  });

  if (editing && quiz.isLoading) return <Loading />;
  if (editing && quiz.isError) return <ErrorState error={quiz.error} onRetry={() => quiz.refetch()} />;

  const moduleId = editing ? quiz.data!.moduleId : Number(params.get('module'));
  const courseId = editing ? quiz.data!.courseId : Number(params.get('course'));
  if (!Number.isFinite(moduleId) || !Number.isFinite(courseId)) {
    return <Alert severity="error">Lien incomplet : ouvrez l'éditeur de quiz depuis le programme du cours.</Alert>;
  }
  return <QuizForm key={quiz.data?.id ?? 'new'} quiz={quiz.data} moduleId={moduleId} courseId={courseId} />;
}

function QuizForm({ quiz, moduleId, courseId }: { quiz?: QuizEditor; moduleId: number; courseId: number }) {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [draft, setDraft] = useState<Draft>(() => toDraft(quiz));
  const [submitted, setSubmitted] = useState(false);
  const [saved, setSaved] = useState(false);
  const [confirmDelete, setConfirmDelete] = useState(false);
  const [generating, setGenerating] = useState(false);
  const ai = useQuery({ queryKey: ['tutor-status'], queryFn: tutorApi.status, staleTime: 60_000 });
  const locked = quiz?.hasAttempts ?? false;
  const errors = validate(draft);
  const valid = errors.general.length === 0 && Object.keys(errors.questions).length === 0;

  const backToCourse = `/studio/courses/${courseId}`;

  const save = useMutation({
    mutationFn: () => (quiz ? trainerQuizApi.update(quiz.id, toPayload(draft)) : trainerQuizApi.create(moduleId, toPayload(draft))),
    onSuccess: (result) => {
      void queryClient.invalidateQueries({ queryKey: ['trainer-course', courseId] });
      queryClient.setQueryData(['trainer-quiz', result.id], result);
      if (quiz) {
        setDraft(toDraft(result));
        setSaved(true);
      } else {
        navigate(`/studio/quizzes/${result.id}`, { replace: true });
      }
    },
  });

  const remove = useMutation({
    mutationFn: () => trainerQuizApi.remove(quiz!.id),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['trainer-course', courseId] });
      navigate(backToCourse, { replace: true });
    },
    onError: () => setConfirmDelete(false),
  });

  const update = (changes: Partial<Draft>) => {
    setSaved(false);
    setDraft((d) => ({ ...d, ...changes }));
  };
  const updateQuestion = (key: string, change: (q: DraftQuestion) => DraftQuestion) => {
    setSaved(false);
    setDraft((d) => ({ ...d, questions: d.questions.map((q) => (q.key === key ? change(q) : q)) }));
  };
  const moveQuestion = (index: number, delta: number) => {
    setSaved(false);
    setDraft((d) => {
      const questions = [...d.questions];
      const [moved] = questions.splice(index, 1);
      questions.splice(index + delta, 0, moved!);
      return { ...d, questions };
    });
  };

  const onSubmit = () => {
    setSubmitted(true);
    if (valid) save.mutate();
  };

  const totalPoints = draft.questions.reduce((sum, q) => sum + (Number(q.points.replace(',', '.')) || 0), 0);

  return (
    <Box
      component="form"
      noValidate
      sx={{ maxWidth: 900 }}
      onSubmit={(event) => {
        event.preventDefault();
        onSubmit();
      }}
    >
      <Link component={RouterLink} to={backToCourse} sx={{ display: 'inline-flex', alignItems: 'center', gap: 0.5, mb: 2 }}>
        <ArrowBack fontSize="small" /> {quiz ? quiz.courseTitle : 'Programme du cours'}
      </Link>
      <Typography variant="h2" component="h1" sx={{ mb: quiz ? 0.5 : 3 }}>
        {quiz ? 'Modifier le quiz' : 'Nouveau quiz'}
      </Typography>
      {quiz && (
        <Typography color="text.secondary" sx={{ mb: 3 }}>
          Module « {quiz.moduleTitle} »
        </Typography>
      )}

      {locked && (
        <Alert severity="info" sx={{ mb: 3 }}>
          Des apprenants ont déjà passé ce quiz. Pour que leurs notes restent justes, vous pouvez corriger le texte des
          questions et des réponses et changer l'ordre, mais pas ajouter, supprimer ou modifier les bonnes réponses.
        </Alert>
      )}

      <Paper variant="outlined" sx={{ p: { xs: 2, sm: 3 }, mb: 3 }}>
        <Typography variant="h4" component="h2" sx={{ mb: 2 }}>
          Paramètres
        </Typography>
        <Stack spacing={2.5}>
          <TextField
            label="Titre du quiz"
            value={draft.title}
            onChange={(e) => update({ title: e.target.value })}
            error={submitted && !draft.title.trim()}
            slotProps={{ htmlInput: { maxLength: 200, 'data-testid': 'quiz-title' } }}
          />
          <TextField
            label="Consignes (facultatif)"
            multiline
            minRows={2}
            value={draft.description}
            onChange={(e) => update({ description: e.target.value })}
            slotProps={{ htmlInput: { maxLength: 1000 } }}
          />
          <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: 'repeat(3, 1fr)' }, gap: 2 }}>
            <TextField
              label="Seuil de réussite (%)"
              value={draft.passingScore}
              onChange={(e) => update({ passingScore: e.target.value.replace(/\D/g, '') })}
              slotProps={{ htmlInput: { inputMode: 'numeric' } }}
            />
            <TextField
              label="Durée (minutes)"
              value={draft.timeLimitMinutes}
              onChange={(e) => update({ timeLimitMinutes: e.target.value.replace(/\D/g, '') })}
              helperText="Vide : sans limite"
              slotProps={{ htmlInput: { inputMode: 'numeric' } }}
            />
            <TextField
              label="Tentatives autorisées"
              value={draft.maxAttempts}
              onChange={(e) => update({ maxAttempts: e.target.value.replace(/\D/g, '') })}
              helperText="Vide : illimitées"
              slotProps={{ htmlInput: { inputMode: 'numeric' } }}
            />
          </Box>
          <Stack direction={{ xs: 'column', sm: 'row' }} spacing={{ xs: 0, sm: 3 }}>
            <FormControlLabel
              control={<Switch checked={draft.shuffleQuestions} onChange={(e) => update({ shuffleQuestions: e.target.checked })} />}
              label="Mélanger l'ordre des questions"
            />
            <FormControlLabel
              control={<Switch checked={draft.showCorrection} onChange={(e) => update({ showCorrection: e.target.checked })} />}
              label="Montrer la correction après l'envoi"
            />
          </Stack>
        </Stack>
      </Paper>

      <Stack direction="row" sx={{ mb: 2, alignItems: 'baseline', justifyContent: 'space-between' }}>
        <Typography variant="h4" component="h2">
          Questions
        </Typography>
        <Typography color="text.secondary">
          {plural(draft.questions.length, 'question')}, {formatPoints(totalPoints)} point{totalPoints > 1 ? 's' : ''}
        </Typography>
      </Stack>

      <Stack spacing={2}>
        {draft.questions.map((question, index) => (
          <QuestionCard
            key={question.key}
            index={index}
            count={draft.questions.length}
            question={question}
            locked={locked}
            error={submitted ? errors.questions[question.key] : undefined}
            onChange={(change) => updateQuestion(question.key, change)}
            onMove={(delta) => moveQuestion(index, delta)}
            onRemove={() => update({ questions: draft.questions.filter((q) => q.key !== question.key) })}
          />
        ))}
      </Stack>

      {!locked && (
        <Stack direction="row" spacing={1.5} useFlexGap sx={{ mt: 2, flexWrap: 'wrap' }}>
          <Button
            startIcon={<Add />}
            variant="outlined"
            onClick={() => update({ questions: [...draft.questions, newQuestion()] })}
            data-testid="add-question"
          >
            Ajouter une question
          </Button>
          {ai.data?.enabled && (
            <Button startIcon={<AutoAwesome />} variant="outlined" onClick={() => setGenerating(true)} data-testid="open-generator">
              Générer avec l'IA
            </Button>
          )}
        </Stack>
      )}
      <QuizGeneratorDialog
        open={generating}
        moduleId={moduleId}
        existing={draft.questions.map((q) => q.text)}
        onClose={() => setGenerating(false)}
        onAdd={(questions) => {
          // The untouched empty question of a new quiz is replaced rather than kept
          const kept = draft.questions.filter((q) => q.id !== null || q.text.trim() || q.choices.some((c) => c.text.trim() && c.text !== 'Vrai' && c.text !== 'Faux'));
          update({ questions: [...kept, ...questions.map(fromPayload)] });
        }}
      />

      {submitted && !valid && (
        <Alert severity="error" sx={{ mt: 3 }}>
          {errors.general.length > 0 ? errors.general.join(' ') : 'Certaines questions sont incomplètes : voir les messages en rouge.'}
        </Alert>
      )}
      {save.isError && (
        <Alert severity="error" sx={{ mt: 3 }}>
          {parseApiError(save.error).message}
        </Alert>
      )}
      {remove.isError && (
        <Alert severity="error" sx={{ mt: 3 }}>
          {parseApiError(remove.error).message}
        </Alert>
      )}

      <Stack
        direction="row"
        spacing={2}
        sx={{
          mt: 3,
          py: 2,
          alignItems: 'center',
          flexWrap: 'wrap',
          rowGap: 1,
          position: 'sticky',
          bottom: 0,
          bgcolor: 'background.default',
          borderTop: 1,
          borderColor: 'divider',
        }}
      >
        <Button type="submit" variant="contained" disabled={save.isPending} data-testid="quiz-save">
          {save.isPending ? 'Enregistrement…' : quiz ? 'Enregistrer le quiz' : 'Créer le quiz'}
        </Button>
        {saved && <Typography color="success.main">Quiz enregistré.</Typography>}
        <Box sx={{ flex: 1 }} />
        {quiz && quiz.questions.length > 0 && <LiveStartButton quizId={quiz.id} />}
        {quiz && (
          <Button component={RouterLink} to={`/studio/quizzes/${quiz.id}/results`}>
            Voir les résultats
          </Button>
        )}
        {quiz && !locked && (
          <Button color="error" onClick={() => setConfirmDelete(true)}>
            Supprimer le quiz
          </Button>
        )}
      </Stack>

      <ConfirmDialog
        open={confirmDelete}
        title="Supprimer ce quiz ?"
        message={`« ${quiz?.title ?? ''} » et ses questions seront supprimés.`}
        confirmLabel="Supprimer le quiz"
        pending={remove.isPending}
        onConfirm={() => remove.mutate()}
        onClose={() => setConfirmDelete(false)}
      />
    </Box>
  );
}

function QuestionCard({
  index,
  count,
  question,
  locked,
  error,
  onChange,
  onMove,
  onRemove,
}: {
  index: number;
  count: number;
  question: DraftQuestion;
  locked: boolean;
  error?: string;
  onChange: (change: (q: DraftQuestion) => DraftQuestion) => void;
  onMove: (delta: number) => void;
  onRemove: () => void;
}) {
  const multiple = question.type === 'MULTIPLE_CHOICE';

  const setType = (type: QuestionType) =>
    onChange((q) => {
      if (type === 'TRUE_FALSE') return { ...q, type, choices: trueFalseChoices() };
      if (q.type === 'TRUE_FALSE') return { ...q, type, choices: [choice('', true), choice(), choice()] };
      // Leaving multiple choice: keep only the first correct answer
      if (type !== 'MULTIPLE_CHOICE') {
        let seen = false;
        return {
          ...q,
          type,
          choices: q.choices.map((c) => {
            const keep = c.correct && !seen;
            if (c.correct) seen = true;
            return { ...c, correct: keep };
          }),
        };
      }
      return { ...q, type };
    });

  const toggleCorrect = (key: string) =>
    onChange((q) => ({
      ...q,
      choices: q.choices.map((c) => (multiple ? (c.key === key ? { ...c, correct: !c.correct } : c) : { ...c, correct: c.key === key })),
    }));

  return (
    <Paper variant="outlined" sx={{ p: { xs: 2, sm: 2.5 }, borderColor: error ? 'error.main' : 'divider' }} data-testid="question-card">
      <Stack direction="row" spacing={1} sx={{ alignItems: 'center', mb: 2 }}>
        <Typography variant="h5" component="h3" sx={{ flex: 1 }}>
          Question {index + 1}
        </Typography>
        <Tooltip title="Monter">
          <span>
            <IconButton size="small" disabled={index === 0} onClick={() => onMove(-1)} aria-label={`Monter la question ${index + 1}`}>
              <ArrowUpward fontSize="small" />
            </IconButton>
          </span>
        </Tooltip>
        <Tooltip title="Descendre">
          <span>
            <IconButton size="small" disabled={index === count - 1} onClick={() => onMove(1)} aria-label={`Descendre la question ${index + 1}`}>
              <ArrowDownward fontSize="small" />
            </IconButton>
          </span>
        </Tooltip>
        {!locked && (
          <Tooltip title="Supprimer la question">
            <IconButton size="small" onClick={onRemove} aria-label={`Supprimer la question ${index + 1}`}>
              <DeleteOutlined fontSize="small" />
            </IconButton>
          </Tooltip>
        )}
      </Stack>

      <Stack spacing={2}>
        <TextField
          label="Énoncé"
          multiline
          minRows={2}
          value={question.text}
          onChange={(e) => onChange((q) => ({ ...q, text: e.target.value }))}
          slotProps={{ htmlInput: { maxLength: 2000, 'data-testid': 'question-text' } }}
        />
        <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '2fr 1fr' }, gap: 2 }}>
          <TextField select label="Type" value={question.type} disabled={locked} onChange={(e) => setType(e.target.value as QuestionType)}>
            {(Object.keys(QUESTION_TYPE_LABELS) as QuestionType[]).map((type) => (
              <MenuItem key={type} value={type}>
                {QUESTION_TYPE_LABELS[type]}
              </MenuItem>
            ))}
          </TextField>
          <TextField
            label="Points"
            value={question.points}
            disabled={locked}
            onChange={(e) => onChange((q) => ({ ...q, points: e.target.value.replace(/[^\d.,]/g, '') }))}
            slotProps={{ htmlInput: { inputMode: 'decimal' } }}
          />
        </Box>

        <Box component="fieldset" sx={{ border: 0, p: 0, m: 0 }}>
          <Typography component="legend" sx={{ fontWeight: 600, mb: 1 }}>
            Réponses {multiple ? '(cochez toutes les bonnes réponses)' : '(sélectionnez la bonne réponse)'}
          </Typography>
          <Stack spacing={1}>
            {question.choices.map((c, i) => (
              <Stack key={c.key} direction="row" spacing={1} sx={{ alignItems: 'center' }}>
                {multiple ? (
                  <Checkbox
                    checked={c.correct}
                    disabled={locked}
                    onChange={() => toggleCorrect(c.key)}
                    slotProps={{ input: { 'aria-label': `Réponse ${i + 1} correcte` } }}
                  />
                ) : (
                  <Radio
                    checked={c.correct}
                    disabled={locked}
                    onChange={() => toggleCorrect(c.key)}
                    slotProps={{ input: { 'aria-label': `Réponse ${i + 1} correcte` } }}
                  />
                )}
                <TextField
                  size="small"
                  placeholder={`Réponse ${i + 1}`}
                  value={c.text}
                  sx={{ flex: 1 }}
                  onChange={(e) =>
                    onChange((q) => ({ ...q, choices: q.choices.map((x) => (x.key === c.key ? { ...x, text: e.target.value } : x)) }))
                  }
                  slotProps={{ htmlInput: { maxLength: 1000, 'aria-label': `Texte de la réponse ${i + 1}`, 'data-testid': 'choice-text' } }}
                />
                {!locked && question.type !== 'TRUE_FALSE' && question.choices.length > 2 && (
                  <IconButton
                    size="small"
                    onClick={() => onChange((q) => ({ ...q, choices: q.choices.filter((x) => x.key !== c.key) }))}
                    aria-label={`Retirer la réponse ${i + 1}`}
                  >
                    <Close fontSize="small" />
                  </IconButton>
                )}
              </Stack>
            ))}
          </Stack>
          {!locked && question.type !== 'TRUE_FALSE' && question.choices.length < 10 && (
            <Button size="small" startIcon={<Add />} sx={{ mt: 1 }} onClick={() => onChange((q) => ({ ...q, choices: [...q.choices, choice()] }))}>
              Ajouter une réponse
            </Button>
          )}
        </Box>

        <TextField
          label="Explication (facultatif)"
          multiline
          minRows={2}
          value={question.explanation}
          onChange={(e) => onChange((q) => ({ ...q, explanation: e.target.value }))}
          helperText="Affichée avec la correction, pour expliquer la bonne réponse"
          slotProps={{ htmlInput: { maxLength: 2000 } }}
        />
        {error && <Alert severity="error">{error}</Alert>}
      </Stack>
    </Paper>
  );
}

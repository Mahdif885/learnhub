import AutoAwesome from '@mui/icons-material/AutoAwesome';
import Check from '@mui/icons-material/Check';
import {
  Alert,
  Box,
  Button,
  Checkbox,
  Chip,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  FormControlLabel,
  FormGroup,
  FormLabel,
  LinearProgress,
  Paper,
  Slider,
  Stack,
  TextField,
  Typography,
} from '@mui/material';
import { useMutation } from '@tanstack/react-query';
import { useEffect, useState } from 'react';
import { parseApiError } from '../../api/client';
import { trainerQuizApi, type GeneratedQuestions } from '../../api/quizzes';
import { visuallyHidden } from '../../lib/a11y';
import { plural, QUESTION_TYPE_LABELS } from '../../lib/format';
import type { QuestionPayload, QuestionType } from '../../types/quiz';

const TYPES: QuestionType[] = ['SINGLE_CHOICE', 'MULTIPLE_CHOICE', 'TRUE_FALSE'];

/**
 * Asks the AI for draft questions on the module's lessons; the trainer picks the ones to add to the quiz.
 * Nothing is saved here: the drafts join the editor, where they can be changed before saving the quiz.
 */
export function QuizGeneratorDialog({
  open,
  moduleId,
  existing,
  onClose,
  onAdd,
}: {
  open: boolean;
  moduleId: number;
  /** Texts of the questions already in the quiz, so the model does not repeat them */
  existing: string[];
  onClose: () => void;
  onAdd: (questions: QuestionPayload[]) => void;
}) {
  const [count, setCount] = useState(5);
  const [types, setTypes] = useState<QuestionType[]>(TYPES);
  const [focus, setFocus] = useState('');
  const [result, setResult] = useState<GeneratedQuestions | null>(null);
  const [selected, setSelected] = useState<Set<number>>(new Set());
  const [elapsed, setElapsed] = useState(0);

  const generate = useMutation({
    mutationFn: () =>
      trainerQuizApi.draftQuestions(moduleId, {
        count,
        types,
        avoid: existing.filter((t) => t.trim()).slice(0, 100),
        focus: focus.trim() || null,
      }),
    onSuccess: (data) => {
      setResult(data);
      setSelected(new Set(data.questions.map((_, i) => i)));
    },
  });

  // Elapsed time while waiting: a local model on a CPU can take a minute
  useEffect(() => {
    if (!generate.isPending) return;
    const started = Date.now();
    const timer = window.setInterval(() => setElapsed(Math.round((Date.now() - started) / 1000)), 1000);
    return () => window.clearInterval(timer);
  }, [generate.isPending]);

  const close = () => {
    if (generate.isPending) return;
    setResult(null);
    generate.reset();
    onClose();
  };
  const toggleType = (type: QuestionType) =>
    setTypes((current) => (current.includes(type) ? current.filter((t) => t !== type) : [...current, type]));
  const toggleQuestion = (index: number) =>
    setSelected((current) => {
      const next = new Set(current);
      if (next.has(index)) next.delete(index);
      else next.add(index);
      return next;
    });

  return (
    <Dialog open={open} onClose={close} fullWidth maxWidth="md" aria-labelledby="generator-title">
      <DialogTitle id="generator-title" sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
        <AutoAwesome color="primary" aria-hidden /> Générer des questions avec l'IA
      </DialogTitle>
      <DialogContent dividers>
        {!result && (
          <Stack spacing={3}>
            <Typography color="text.secondary">
              Le modèle lit le texte des leçons de ce module (et le contenu des PDF) et propose des questions avec leurs réponses
              et une explication. Vous choisissez ensuite celles à ajouter et pouvez les modifier : rien n'est enregistré avant
              que vous enregistriez le quiz.
            </Typography>
            <Box>
              <FormLabel id="generator-count">Nombre de questions : {count}</FormLabel>
              <Slider
                aria-labelledby="generator-count"
                value={count}
                onChange={(_, value) => setCount(value as number)}
                min={1}
                max={10}
                step={1}
                marks
                disabled={generate.isPending}
                sx={{ maxWidth: 360, display: 'block' }}
              />
            </Box>
            <Box component="fieldset" sx={{ border: 0, p: 0, m: 0 }}>
              <FormLabel component="legend">Types de questions</FormLabel>
              <FormGroup row>
                {TYPES.map((type) => (
                  <FormControlLabel
                    key={type}
                    control={<Checkbox checked={types.includes(type)} onChange={() => toggleType(type)} disabled={generate.isPending} />}
                    label={QUESTION_TYPE_LABELS[type]}
                  />
                ))}
              </FormGroup>
            </Box>
            <TextField
              label="Consigne (facultatif)"
              placeholder="Ex. : insister sur les cas d'erreur, niveau débutant"
              value={focus}
              onChange={(e) => setFocus(e.target.value)}
              disabled={generate.isPending}
              slotProps={{ htmlInput: { maxLength: 300 } }}
            />
            {generate.isPending && (
              <Box role="status">
                <LinearProgress sx={{ mb: 1 }} />
                <Typography variant="body2" color="text.secondary">
                  Rédaction en cours… {elapsed} s. Avec le modèle local, comptez jusqu'à une ou deux minutes.
                </Typography>
              </Box>
            )}
            {generate.isError && <Alert severity="error">{parseApiError(generate.error).message}</Alert>}
          </Stack>
        )}

        {result && (
          <Stack spacing={2}>
            <Alert severity="info">
              Questions écrites par une IA ({result.model}) : vérifiez chaque bonne réponse avant de publier.
              {result.rejected > 0 &&
                ` ${plural(result.rejected, 'proposition incomplète ou en double a été écartée', 'propositions incomplètes ou en double ont été écartées')}.`}
            </Alert>
            <Stack component="ul" spacing={1.5} sx={{ listStyle: 'none', p: 0, m: 0 }} data-testid="generated-questions">
              {result.questions.map((q, index) => (
                <Paper
                  component="li"
                  key={index}
                  variant="outlined"
                  sx={{ p: 2, borderColor: selected.has(index) ? 'primary.main' : 'divider', opacity: selected.has(index) ? 1 : 0.7 }}
                >
                  <FormControlLabel
                    sx={{ alignItems: 'flex-start', m: 0, width: '100%' }}
                    control={<Checkbox checked={selected.has(index)} onChange={() => toggleQuestion(index)} sx={{ mt: -0.75 }} />}
                    label={
                      <Box sx={{ minWidth: 0 }}>
                        <Stack direction="row" spacing={1} useFlexGap sx={{ alignItems: 'center', flexWrap: 'wrap', mb: 0.5 }}>
                          <Typography sx={{ fontWeight: 600 }}>{q.text}</Typography>
                          <Chip size="small" variant="outlined" label={QUESTION_TYPE_LABELS[q.type]} />
                        </Stack>
                        <Box component="ul" sx={{ m: 0, pl: 2.5 }}>
                          {q.choices.map((c, i) => (
                            <Typography component="li" key={i} variant="body2" sx={{ fontWeight: c.correct ? 600 : 400 }}>
                              {c.text}
                              {c.correct && (
                                <>
                                  <Check fontSize="inherit" sx={{ ml: 0.5, verticalAlign: 'middle', color: 'success.main' }} aria-hidden />
                                  <Box component="span" sx={visuallyHidden}>
                                    (bonne réponse)
                                  </Box>
                                </>
                              )}
                            </Typography>
                          ))}
                        </Box>
                        {q.explanation && (
                          <Typography variant="body2" color="text.secondary" sx={{ mt: 0.75 }}>
                            {q.explanation}
                          </Typography>
                        )}
                      </Box>
                    }
                  />
                </Paper>
              ))}
            </Stack>
          </Stack>
        )}
      </DialogContent>
      <DialogActions>
        {!result ? (
          <>
            <Button onClick={close} disabled={generate.isPending}>
              Annuler
            </Button>
            <Button
              variant="contained"
              startIcon={<AutoAwesome />}
              onClick={() => {
                setElapsed(0);
                generate.mutate();
              }}
              disabled={generate.isPending || types.length === 0}
              data-testid="generate-questions"
            >
              Générer
            </Button>
          </>
        ) : (
          <>
            <Button
              onClick={() => {
                setResult(null);
                generate.reset();
              }}
            >
              Recommencer
            </Button>
            <Button
              variant="contained"
              disabled={selected.size === 0}
              data-testid="add-generated"
              onClick={() => {
                onAdd(result.questions.filter((_, i) => selected.has(i)));
                setResult(null);
                generate.reset();
                onClose();
              }}
            >
              Ajouter {plural(selected.size, 'question')}
            </Button>
          </>
        )}
      </DialogActions>
    </Dialog>
  );
}

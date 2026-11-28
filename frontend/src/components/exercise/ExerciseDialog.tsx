import PlayArrow from '@mui/icons-material/PlayArrow';
import { Alert, Box, Button, Dialog, DialogActions, DialogContent, DialogTitle, Stack, TextField, Typography } from '@mui/material';
import { useMutation, useQuery } from '@tanstack/react-query';
import axios from 'axios';
import { useState } from 'react';
import { parseApiError } from '../../api/client';
import { exerciseApi, type ExercisePayload } from '../../api/exercises';
import { runExercise, type RunResult } from '../../lib/codeRunner';
import { Loading } from '../QueryState';
import { CodeEditor } from './CodeEditor';
import { TestResults } from './TestResults';

const EXAMPLE_TESTS = `test("additionne deux nombres", () => {
  expect(somme(2, 3)).toBe(5);
});

test("renvoie un tableau trié", () => {
  expect(trier([3, 1, 2])).toEqual([1, 2, 3]);
});`;

/** The trainer writes the exercise of a lesson; "Tester la solution" checks the tests against the reference solution. */
export function ExerciseDialog({ lessonId, lessonTitle, onClose }: { lessonId: number; lessonTitle: string; onClose: () => void }) {
  const existing = useQuery({
    queryKey: ['trainer-exercise', lessonId],
    queryFn: () =>
      exerciseApi.forTrainer(lessonId).catch((e: unknown) => {
        if (axios.isAxiosError(e) && e.response?.status === 404) return null;
        throw e;
      }),
    gcTime: 0,
  });
  return (
    <Dialog open onClose={onClose} fullWidth maxWidth="md" aria-labelledby="exercise-dialog-title">
      <DialogTitle id="exercise-dialog-title">Exercice de code · {lessonTitle}</DialogTitle>
      {existing.isLoading ? (
        <DialogContent>
          <Loading />
        </DialogContent>
      ) : (
        <ExerciseForm lessonId={lessonId} initial={existing.data ?? null} onClose={onClose} />
      )}
    </Dialog>
  );
}

function ExerciseForm({ lessonId, initial, onClose }: { lessonId: number; initial: ExercisePayload | null; onClose: () => void }) {
  const [instructions, setInstructions] = useState(initial?.instructions ?? '');
  const [starterCode, setStarterCode] = useState(initial?.starterCode ?? '');
  const [tests, setTests] = useState(initial?.tests ?? '');
  const [solution, setSolution] = useState(initial?.solution ?? '');
  const [check, setCheck] = useState<RunResult | null>(null);

  const save = useMutation({
    mutationFn: () => exerciseApi.save(lessonId, { instructions, starterCode, tests, solution: solution.trim() ? solution : null }),
    onSuccess: onClose,
  });
  const remove = useMutation({ mutationFn: () => exerciseApi.remove(lessonId), onSuccess: onClose });

  return (
    <>
      <DialogContent dividers>
        <Stack spacing={2.5}>
          <Typography color="text.secondary">
            Un exercice JavaScript sous la leçon. Les tests s'exécutent dans le navigateur de l'apprenant ; quand ils passent
            tous, la leçon est marquée terminée. Vocabulaire disponible : <code>test(nom, fn)</code>,{' '}
            <code>expect(x).toBe(y)</code>, <code>toEqual</code>, <code>toBeTruthy</code>, <code>toBeFalsy</code>,{' '}
            <code>toContain</code>, <code>toThrow</code>.
          </Typography>
          <TextField
            label="Consigne"
            value={instructions}
            onChange={(e) => setInstructions(e.target.value)}
            multiline
            minRows={3}
            required
            helperText="Mise en forme Markdown : `code`, **gras**, listes."
            slotProps={{ htmlInput: { maxLength: 4000 } }}
          />
          <CodeEditor label="Code de départ" value={starterCode} onChange={setStarterCode} minRows={5} />
          <Box>
            <CodeEditor label="Tests" value={tests} onChange={setTests} minRows={6} />
            {!tests.trim() && (
              <Button size="small" onClick={() => setTests(EXAMPLE_TESTS)} sx={{ mt: 0.5 }}>
                Insérer un exemple
              </Button>
            )}
          </Box>
          <CodeEditor label="Solution de référence (montrée à l'apprenant une fois réussi)" value={solution} onChange={setSolution} minRows={5} />
          <Box>
            <Button
              startIcon={<PlayArrow />}
              variant="outlined"
              disabled={!solution.trim() || !tests.trim()}
              onClick={async () => setCheck(await runExercise(solution, tests))}
            >
              Tester la solution
            </Button>
            {check && (
              <Box sx={{ mt: 1.5 }}>
                <TestResults result={check} />
              </Box>
            )}
          </Box>
          {(save.isError || remove.isError) && <Alert severity="error">{parseApiError(save.error ?? remove.error).message}</Alert>}
        </Stack>
      </DialogContent>
      <DialogActions>
        {initial && (
          <Button color="error" onClick={() => remove.mutate()} disabled={remove.isPending} sx={{ mr: 'auto' }}>
            Supprimer l'exercice
          </Button>
        )}
        <Button onClick={onClose}>Annuler</Button>
        <Button variant="contained" onClick={() => save.mutate()} disabled={save.isPending || !instructions.trim() || !tests.trim()}>
          Enregistrer
        </Button>
      </DialogActions>
    </>
  );
}

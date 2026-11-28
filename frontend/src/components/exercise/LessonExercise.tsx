import CodeOutlined from '@mui/icons-material/CodeOutlined';
import PlayArrow from '@mui/icons-material/PlayArrow';
import RestartAlt from '@mui/icons-material/RestartAlt';
import { Alert, Box, Button, Chip, Collapse, Paper, Stack, Typography } from '@mui/material';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { exerciseApi, type LearnerExercise } from '../../api/exercises';
import { runExercise, type RunResult } from '../../lib/codeRunner';
import { RichText } from '../content/RichText';
import { CodeEditor } from './CodeEditor';
import { TestResults } from './TestResults';

/**
 * The lesson's JavaScript exercise, if it has one: instructions, an editor with the learner's last code,
 * and "Lancer les tests". The tests run in the browser; a first full pass completes the lesson.
 */
export function LessonExercise({ lessonId, slug }: { lessonId: number; slug: string }) {
  const exercise = useQuery({ queryKey: ['exercise', lessonId], queryFn: () => exerciseApi.forLesson(lessonId) });
  if (!exercise.data?.exists) return null;
  return <ExercisePanel key={lessonId} exercise={exercise.data} slug={slug} />;
}

function ExercisePanel({ exercise, slug }: { exercise: LearnerExercise; slug: string }) {
  const queryClient = useQueryClient();
  const [code, setCode] = useState(exercise.myCode ?? exercise.starterCode ?? '');
  const [result, setResult] = useState<RunResult | null>(null);
  const [running, setRunning] = useState(false);
  const [showTests, setShowTests] = useState(false);
  const [showSolution, setShowSolution] = useState(false);

  const save = useMutation({
    mutationFn: (passed: boolean) => exerciseApi.submit(exercise.lessonId, code, passed),
    onSuccess: (data, passed) => {
      queryClient.setQueryData(['exercise', exercise.lessonId], data);
      if (passed) {
        // The lesson is now completed: refresh the check mark and the course progress
        void queryClient.invalidateQueries({ queryKey: ['lesson', exercise.lessonId] });
        void queryClient.invalidateQueries({ queryKey: ['course', slug] });
      }
    },
  });

  const run = async () => {
    setRunning(true);
    const outcome = await runExercise(code, exercise.tests ?? '');
    setResult(outcome);
    setRunning(false);
    save.mutate(outcome.passed);
  };

  return (
    <Paper variant="outlined" component="section" aria-labelledby="exercise-title" sx={{ mt: 4, p: { xs: 2, sm: 3 } }} data-testid="lesson-exercise">
      <Stack direction="row" spacing={1.25} sx={{ alignItems: 'center', mb: 1.5, flexWrap: 'wrap' }} useFlexGap>
        <CodeOutlined color="primary" aria-hidden />
        <Typography id="exercise-title" variant="h4" component="h2" sx={{ flex: 1 }}>
          Exercice pratique
        </Typography>
        {exercise.passed && <Chip color="success" label="Réussi" size="small" />}
      </Stack>
      <RichText text={exercise.instructions ?? ''} sx={{ mb: 2 }} />

      <CodeEditor label="Votre code (JavaScript)" value={code} onChange={setCode} minRows={8} testId="exercise-code" />

      <Stack direction="row" spacing={1} useFlexGap sx={{ mt: 2, flexWrap: 'wrap' }}>
        <Button variant="contained" startIcon={<PlayArrow />} onClick={run} disabled={running} data-testid="run-tests">
          {running ? 'Exécution…' : 'Lancer les tests'}
        </Button>
        <Button startIcon={<RestartAlt />} onClick={() => setCode(exercise.starterCode ?? '')} disabled={running}>
          Repartir du code de départ
        </Button>
        <Button onClick={() => setShowTests((v) => !v)} aria-expanded={showTests}>
          {showTests ? 'Masquer les tests' : 'Voir les tests'}
        </Button>
      </Stack>

      <Collapse in={showTests} unmountOnExit>
        <Box sx={{ mt: 2 }}>
          <CodeEditor label="Tests" value={exercise.tests ?? ''} readOnly minRows={3} />
        </Box>
      </Collapse>

      {result && (
        <Box sx={{ mt: 2.5 }}>
          <TestResults result={result} />
          {result.passed && (
            <Alert severity="success" sx={{ mt: 2 }}>
              Bravo, votre code passe tous les tests. La leçon est marquée comme terminée.
            </Alert>
          )}
        </Box>
      )}

      {exercise.passed && exercise.solution && (
        <Box sx={{ mt: 2.5 }}>
          <Button onClick={() => setShowSolution((v) => !v)} aria-expanded={showSolution}>
            {showSolution ? 'Masquer la solution du formateur' : 'Comparer avec la solution du formateur'}
          </Button>
          <Collapse in={showSolution} unmountOnExit>
            <Box sx={{ mt: 1 }}>
              <CodeEditor label="Solution du formateur" value={exercise.solution} readOnly minRows={3} />
            </Box>
          </Collapse>
        </Box>
      )}
      <Typography variant="body2" color="text.secondary" sx={{ mt: 2 }}>
        Le code s'exécute dans votre navigateur, isolé de la page et arrêté au bout de 3 secondes.
      </Typography>
    </Paper>
  );
}

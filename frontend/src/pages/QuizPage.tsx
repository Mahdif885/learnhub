import { visuallyHidden } from '../lib/a11y';
import ArrowBack from '@mui/icons-material/ArrowBack';
import {
  Alert,
  Box,
  Button,
  Link,
  Paper,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Typography,
} from '@mui/material';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Link as RouterLink, useParams, useSearchParams } from 'react-router-dom';
import { parseApiError } from '../api/client';
import { catalogApi } from '../api/courses';
import { quizApi } from '../api/quizzes';
import { ProgramNav } from '../components/course/ProgramNav';
import { QuizResultView } from '../components/quiz/QuizResultView';
import { QuizRunner } from '../components/quiz/QuizRunner';
import { ResultChip } from '../components/quiz/ResultChip';
import { ErrorState, Loading } from '../components/QueryState';
import { formatDateTime, formatDuration, formatPercent, formatPoints, plural } from '../lib/format';
import type { AttemptResult, QuizInfo } from '../types/quiz';

/**
 * A quiz for a learner. Without ?attempt: the rules and history, with a start button.
 * With ?attempt=ID: that attempt, running (the player) or finished (the correction).
 */
export function QuizPage() {
  const { slug = '', quizId = '' } = useParams();
  const id = Number(quizId);
  const [params, setParams] = useSearchParams();
  const attemptId = params.get('attempt') ? Number(params.get('attempt')) : null;
  const queryClient = useQueryClient();

  const info = useQuery({ queryKey: ['quiz-info', id], queryFn: () => quizApi.info(id) });
  const course = useQuery({ queryKey: ['course', slug], queryFn: () => catalogApi.bySlug(slug) });
  const attempt = useQuery({
    queryKey: ['attempt', attemptId],
    queryFn: () => quizApi.attempt(attemptId!),
    enabled: attemptId !== null,
    staleTime: 0,
  });

  const openAttempt = (attempt: number) => setParams({ attempt: String(attempt) });

  const start = useMutation({
    mutationFn: () => quizApi.start(id),
    onSuccess: (started) => {
      queryClient.setQueryData(['attempt', started.id], { status: 'IN_PROGRESS', inProgress: started, result: null });
      void queryClient.invalidateQueries({ queryKey: ['quiz-info', id] });
      openAttempt(started.id);
    },
  });

  const onFinished = (result: AttemptResult) => {
    queryClient.setQueryData(['attempt', result.attempt.id], { status: result.attempt.status, inProgress: null, result });
    void queryClient.invalidateQueries({ queryKey: ['quiz-info', id] });
    // A passed quiz counts in the course progress.
    void queryClient.invalidateQueries({ queryKey: ['course', slug] });
    void queryClient.invalidateQueries({ queryKey: ['enrollments'] });
    void queryClient.invalidateQueries({ queryKey: ['certificates'] });
    window.scrollTo({ top: 0 });
  };

  if (info.isLoading) return <Loading />;
  if (info.isError) return <ErrorState error={info.error} onRetry={() => info.refetch()} />;
  if (!info.data) return null;
  const quiz = info.data;

  const header = (
    <>
      <Link
        component={RouterLink}
        to={attemptId ? `/learn/${slug}/quiz/${id}` : `/catalog/${slug}`}
        sx={{ display: 'inline-flex', alignItems: 'center', gap: 0.5, mb: 2 }}
        onClick={() => attemptId && void info.refetch()}
      >
        <ArrowBack fontSize="small" /> {attemptId ? 'Retour au quiz' : quiz.courseTitle}
      </Link>
      <Typography variant="body2" color="text.secondary">
        Quiz du module « {quiz.moduleTitle} »
      </Typography>
      <Typography variant="h2" component="h1" sx={{ mb: 3 }} data-testid="quiz-title">
        {quiz.title}
      </Typography>
    </>
  );

  if (attemptId !== null) {
    return (
      <Box sx={{ maxWidth: 820 }}>
        {header}
        {attempt.isLoading && <Loading />}
        {attempt.isError && <ErrorState error={attempt.error} />}
        {attempt.data?.inProgress && <QuizRunner key={attempt.data.inProgress.id} attempt={attempt.data.inProgress} onFinished={onFinished} />}
        {attempt.data?.result && (
          <>
            <QuizResultView result={attempt.data.result} />
            <AfterResult quiz={quiz} slug={slug} pending={start.isPending} onRetry={() => start.mutate()} />
            {course.data && <ProgramNav course={course.data} slug={slug} current={{ kind: 'quiz', id }} />}
          </>
        )}
      </Box>
    );
  }

  const rules = [
    plural(quiz.questionCount, 'question') + `, ${formatPoints(quiz.totalPoints)} points`,
    quiz.timeLimitSeconds ? `${formatDuration(quiz.timeLimitSeconds)} pour répondre, envoi automatique à la fin` : 'Pas de limite de temps',
    `Réussite à partir de ${quiz.passingScore} %`,
    quiz.maxAttempts
      ? `${plural(quiz.maxAttempts, 'tentative')} au total${quiz.attemptsLeft !== null ? `, il vous en reste ${quiz.attemptsLeft}` : ''}`
      : 'Tentatives illimitées',
  ];

  return (
    <Box sx={{ maxWidth: 820 }}>
      {header}
      {quiz.description && <Typography sx={{ mb: 3, whiteSpace: 'pre-line', maxWidth: '68ch' }}>{quiz.description}</Typography>}

      <Paper variant="outlined" sx={{ p: { xs: 2, sm: 3 }, mb: 3 }}>
        <Box component="ul" sx={{ m: 0, pl: 2.5, '& li': { mb: 0.5 } }}>
          {rules.map((rule) => (
            <li key={rule}>
              <Typography>{rule}</Typography>
            </li>
          ))}
        </Box>
        {quiz.bestPercentage !== null && (
          <Typography sx={{ mt: 2, fontWeight: 600 }}>
            Votre meilleur score : {formatPercent(quiz.bestPercentage)}
            {quiz.passed ? ', quiz réussi' : ''}
          </Typography>
        )}
      </Paper>

      {start.isError && (
        <Alert severity="error" sx={{ mb: 2 }}>
          {parseApiError(start.error).message}
        </Alert>
      )}
      {quiz.blockedReason && (
        <Alert severity="info" sx={{ mb: 2 }}>
          {quiz.blockedReason}
        </Alert>
      )}
      {quiz.inProgressAttemptId ? (
        <Button variant="contained" size="large" onClick={() => openAttempt(quiz.inProgressAttemptId!)} data-testid="resume-quiz">
          Reprendre la tentative en cours
        </Button>
      ) : (
        quiz.canStart && (
          <Button variant="contained" size="large" disabled={start.isPending} onClick={() => start.mutate()} data-testid="start-quiz">
            {quiz.attemptsUsed > 0 ? 'Nouvelle tentative' : 'Commencer le quiz'}
          </Button>
        )
      )}

      {quiz.attempts.length > 0 && (
        <>
          <Typography variant="h4" component="h2" sx={{ mt: 5, mb: 2 }}>
            Vos tentatives
          </Typography>
          <TableContainer component={Paper} variant="outlined">
            <Table size="small" aria-label="Vos tentatives">
              <TableHead>
                <TableRow>
                  <TableCell>Tentative</TableCell>
                  <TableCell>Date</TableCell>
                  <TableCell align="right">Score</TableCell>
                  <TableCell>Résultat</TableCell>
                  <TableCell sx={{ position: 'relative' }}>
                  <Box component="span" sx={visuallyHidden}>Actions</Box>
                </TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {quiz.attempts.map((a) => (
                  <TableRow key={a.id}>
                    <TableCell>{a.attemptNumber}</TableCell>
                    <TableCell>{formatDateTime(a.submittedAt ?? a.startedAt)}</TableCell>
                    <TableCell align="right">{a.percentage === null ? '–' : formatPercent(a.percentage)}</TableCell>
                    <TableCell>
                      <ResultChip attempt={a} />
                    </TableCell>
                    <TableCell align="right">
                      <Button size="small" onClick={() => openAttempt(a.id)}>
                        {a.status === 'IN_PROGRESS' ? 'Reprendre' : 'Voir la correction'}
                      </Button>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </TableContainer>
        </>
      )}
      {course.data && <ProgramNav course={course.data} slug={slug} current={{ kind: 'quiz', id }} emphasizeNext={quiz.passed} />}
    </Box>
  );
}

function AfterResult({ quiz, slug, pending, onRetry }: { quiz: QuizInfo; slug: string; pending: boolean; onRetry: () => void }) {
  return (
    <Stack direction="row" spacing={2} sx={{ mt: 4, flexWrap: 'wrap', rowGap: 1 }}>
      <Button variant="contained" component={RouterLink} to={`/catalog/${slug}`}>
        Retour au cours
      </Button>
      {quiz.canStart && !quiz.inProgressAttemptId && (
        <Button variant="outlined" disabled={pending} onClick={onRetry} data-testid="retry-quiz">
          Nouvelle tentative{quiz.attemptsLeft !== null ? ` (${quiz.attemptsLeft} restante${quiz.attemptsLeft > 1 ? 's' : ''})` : ''}
        </Button>
      )}
    </Stack>
  );
}

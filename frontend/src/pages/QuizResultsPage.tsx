import ArrowBack from '@mui/icons-material/ArrowBack';
import {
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
import { useQuery } from '@tanstack/react-query';
import { Link as RouterLink, useParams } from 'react-router-dom';
import { trainerQuizApi } from '../api/quizzes';
import { ErrorState, Loading } from '../components/QueryState';
import { useSubscription } from '../realtime/RealtimeProvider';
import { formatDateTime, formatPercent, formatPoints } from '../lib/format';
import type { NotificationMessage } from '../types';
import { ResultChip } from '../components/quiz/ResultChip';

/** Results of one quiz for its trainer: headline numbers, success per question, every attempt. */
export function QuizResultsPage() {
  const id = Number(useParams().quizId);
  const results = useQuery({ queryKey: ['quiz-results', id], queryFn: () => trainerQuizApi.results(id) });

  // A learner submits this quiz: refresh the numbers live.
  useSubscription<NotificationMessage>(
    results.data ? `/topic/courses/${results.data.courseId}/activity` : null,
    (message) => {
      if (message.type === 'QUIZ_SUBMITTED' && message.data.quizId === id) void results.refetch();
    },
  );

  if (results.isLoading) return <Loading />;
  if (results.isError) return <ErrorState error={results.error} onRetry={() => results.refetch()} />;
  if (!results.data) return null;
  const r = results.data;

  const tiles = [
    { label: 'Tentatives notées', value: String(r.attemptCount) },
    { label: 'Apprenants', value: String(r.learnerCount) },
    { label: 'Score moyen', value: r.averagePercentage === null ? '–' : formatPercent(r.averagePercentage) },
    { label: `Ont réussi (seuil ${r.passingScore} %)`, value: r.passRate === null ? '–' : formatPercent(r.passRate) },
  ];

  return (
    <Box sx={{ maxWidth: 1000 }}>
      <Link
        component={RouterLink}
        to={`/studio/courses/${r.courseId}`}
        sx={{ display: 'inline-flex', alignItems: 'center', gap: 0.5, mb: 2 }}
      >
        <ArrowBack fontSize="small" /> {r.courseTitle}
      </Link>
      <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2} sx={{ mb: 3, justifyContent: 'space-between', alignItems: { sm: 'flex-end' } }}>
        <Box>
          <Typography color="text.secondary">Résultats du quiz</Typography>
          <Typography variant="h2" component="h1">
            {r.title}
          </Typography>
        </Box>
        <Button variant="outlined" component={RouterLink} to={`/studio/quizzes/${r.quizId}`}>
          Modifier le quiz
        </Button>
      </Stack>

      <Box
        component="dl"
        sx={{ m: 0, mb: 4, display: 'grid', gridTemplateColumns: { xs: '1fr 1fr', md: 'repeat(4, 1fr)' }, gap: 2 }}
      >
        {tiles.map((tile) => (
          <Paper key={tile.label} variant="outlined" sx={{ p: 2 }}>
            <Typography component="dt" variant="body2" color="text.secondary">
              {tile.label}
            </Typography>
            <Typography component="dd" sx={{ m: 0, fontFamily: '"Bricolage Grotesque", sans-serif', fontWeight: 700, fontSize: '2rem' }}>
              {tile.value}
            </Typography>
          </Paper>
        ))}
      </Box>

      {r.attemptCount === 0 ? (
        <Paper variant="outlined" sx={{ p: 3 }}>
          <Typography variant="h4" component="p" sx={{ mb: 1 }}>
            Aucun apprenant n'a encore passé ce quiz
          </Typography>
          <Typography color="text.secondary">
            Les résultats s'afficheront ici et se mettront à jour dès qu'une tentative sera envoyée.
          </Typography>
        </Paper>
      ) : (
        <>
          <Typography variant="h4" component="h2" sx={{ mb: 0.5 }}>
            Réussite par question
          </Typography>
          <Typography color="text.secondary" sx={{ mb: 2 }}>
            Part des réponses correctes. Une question souvent ratée peut signaler une leçon à clarifier.
          </Typography>
          <Paper variant="outlined" sx={{ p: { xs: 2, sm: 3 }, mb: 4 }}>
            <Stack component="ol" spacing={2} sx={{ listStyle: 'none', m: 0, p: 0 }}>
              {r.questions.map((q, index) => (
                <Box component="li" key={q.questionId}>
                  <Stack direction="row" spacing={2} sx={{ justifyContent: 'space-between', mb: 0.75 }}>
                    <Typography sx={{ minWidth: 0 }}>
                      <Box component="span" sx={{ color: 'text.secondary', mr: 1 }}>
                        Q{index + 1}
                      </Box>
                      {q.text}
                    </Typography>
                    <Typography sx={{ fontWeight: 600, whiteSpace: 'nowrap' }}>
                      {q.successRate === null ? '–' : formatPercent(q.successRate)}
                    </Typography>
                  </Stack>
                  <Box
                    role="img"
                    aria-label={`Question ${index + 1} : ${q.successRate === null ? 'aucune réponse' : formatPercent(q.successRate) + ' de réponses correctes'}`}
                    sx={{ height: 8, borderRadius: 4, bgcolor: 'action.hover', overflow: 'hidden' }}
                  >
                    <Box sx={{ height: '100%', width: `${q.successRate ?? 0}%`, bgcolor: 'primary.main', borderRadius: 4 }} />
                  </Box>
                </Box>
              ))}
            </Stack>
          </Paper>

          <Typography variant="h4" component="h2" sx={{ mb: 2 }}>
            Tentatives
          </Typography>
          <TableContainer component={Paper} variant="outlined" tabIndex={0} role="region" aria-label="Tentatives, défilement horizontal">
            <Table size="small" aria-label="Tentatives des apprenants">
              <TableHead>
                <TableRow>
                  <TableCell>Apprenant</TableCell>
                  <TableCell align="right">Tentative</TableCell>
                  <TableCell align="right">Score</TableCell>
                  <TableCell>Résultat</TableCell>
                  <TableCell>Envoyée le</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {r.attempts.map(({ learnerName, learnerEmail, attempt }) => (
                  <TableRow key={attempt.id}>
                    <TableCell>
                      <Typography variant="body2" sx={{ fontWeight: 600 }}>
                        {learnerName}
                      </Typography>
                      <Typography variant="body2" color="text.secondary">
                        {learnerEmail}
                      </Typography>
                    </TableCell>
                    <TableCell align="right">{attempt.attemptNumber}</TableCell>
                    <TableCell align="right">
                      {formatPercent(attempt.percentage)}
                      <Typography variant="body2" color="text.secondary">
                        {formatPoints(attempt.score ?? 0)} / {formatPoints(attempt.maxScore ?? 0)} pts
                      </Typography>
                    </TableCell>
                    <TableCell>
                      <ResultChip attempt={attempt} />
                    </TableCell>
                    <TableCell>{formatDateTime(attempt.submittedAt)}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </TableContainer>
        </>
      )}
    </Box>
  );
}

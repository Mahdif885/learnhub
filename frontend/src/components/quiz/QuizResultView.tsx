import Cancel from '@mui/icons-material/Cancel';
import CheckCircle from '@mui/icons-material/CheckCircle';
import { Alert, Box, Paper, Stack, Typography } from '@mui/material';
import { formatPercent, formatPoints } from '../../lib/format';
import { tokens } from '../../theme/theme';
import type { AttemptResult, QuestionResult } from '../../types/quiz';

/**
 * Graded attempt: the score first, then the correction question by question.
 * Saffron marks a passed quiz, the same color as progress and certificates.
 */
export function QuizResultView({ result }: { result: AttemptResult }) {
  const { attempt } = result;
  const passed = attempt.passed === true;
  const expired = attempt.status === 'EXPIRED';

  return (
    <Box>
      <Paper
        variant="outlined"
        sx={{
          p: { xs: 2.5, sm: 4 },
          mb: 4,
          borderWidth: 2,
          borderColor: passed ? tokens.saffron : 'divider',
          display: 'grid',
          gridTemplateColumns: { xs: '1fr', sm: 'auto 1fr' },
          gap: { xs: 1, sm: 4 },
          alignItems: 'center',
        }}
        data-testid="quiz-result"
      >
        <Typography
          sx={{
            fontFamily: '"Bricolage Grotesque", sans-serif',
            fontWeight: 700,
            fontSize: { xs: '3.5rem', sm: '4.5rem' },
            lineHeight: 1,
            letterSpacing: '-0.03em',
          }}
          data-testid="quiz-score"
        >
          {formatPercent(attempt.percentage)}
        </Typography>
        <Box>
          <Typography variant="h3" component="p" sx={{ mb: 0.5 }} data-testid="quiz-verdict">
            {expired ? 'Temps écoulé' : passed ? 'Quiz réussi' : 'Pas encore réussi'}
          </Typography>
          <Typography color="text.secondary">
            {formatPoints(attempt.score ?? 0)} sur {formatPoints(attempt.maxScore ?? 0)} points, seuil de réussite{' '}
            {result.passingScore} %.
            {expired && ' Les réponses ne sont pas arrivées avant la fin du temps imparti.'}
          </Typography>
        </Box>
      </Paper>

      {!expired && (
        <>
          <Typography variant="h4" component="h2" sx={{ mb: 2 }}>
            {result.showCorrection ? 'Correction' : 'Vos réponses'}
          </Typography>
          {!result.showCorrection && (
            <Alert severity="info" sx={{ mb: 2 }}>
              Le formateur a choisi de ne pas afficher les bonnes réponses de ce quiz.
            </Alert>
          )}
          <Stack spacing={2}>
            {result.questions.map((q, i) => (
              <QuestionCorrection key={q.id} index={i} question={q} reveal={result.showCorrection} />
            ))}
          </Stack>
        </>
      )}
    </Box>
  );
}

function QuestionCorrection({ index, question, reveal }: { index: number; question: QuestionResult; reveal: boolean }) {
  const Icon = question.correct ? CheckCircle : Cancel;
  return (
    <Paper variant="outlined" sx={{ p: { xs: 2, sm: 2.5 } }}>
      <Stack direction="row" spacing={1.5} sx={{ alignItems: 'flex-start', mb: 1.5 }}>
        <Icon sx={{ color: question.correct ? 'success.main' : 'error.main', mt: 0.25 }} />
        <Box sx={{ flex: 1, minWidth: 0 }}>
          <Typography variant="body2" color="text.secondary">
            Question {index + 1}, {question.correct ? 'correcte' : 'incorrecte'}, {formatPoints(question.earnedPoints)} /{' '}
            {formatPoints(question.points)} pt
          </Typography>
          <Typography sx={{ fontWeight: 600, whiteSpace: 'pre-line' }}>{question.text}</Typography>
        </Box>
      </Stack>
      <Stack component="ul" spacing={0.75} sx={{ listStyle: 'none', m: 0, p: 0, pl: { sm: 4.5 } }}>
        {question.choices.map((c) => {
          const chosen = question.selectedChoiceIds.includes(c.id);
          const right = reveal && question.correctChoiceIds?.includes(c.id);
          const tags = [chosen && 'votre réponse', right && 'bonne réponse'].filter(Boolean).join(', ');
          return (
            <Box
              component="li"
              key={c.id}
              sx={{
                px: 1.5,
                py: 0.75,
                borderRadius: 1.5,
                border: 1,
                borderColor: right ? 'success.main' : chosen ? 'text.secondary' : 'divider',
                bgcolor: right ? 'action.hover' : 'transparent',
                display: 'flex',
                justifyContent: 'space-between',
                gap: 2,
              }}
            >
              <Typography>{c.text}</Typography>
              {tags && (
                <Typography variant="body2" sx={{ fontWeight: 600, color: right ? 'success.main' : 'text.secondary', whiteSpace: 'nowrap' }}>
                  {tags}
                </Typography>
              )}
            </Box>
          );
        })}
      </Stack>
      {reveal && question.explanation && (
        <Typography color="text.secondary" sx={{ mt: 1.5, pl: { sm: 4.5 }, whiteSpace: 'pre-line' }}>
          {question.explanation}
        </Typography>
      )}
    </Paper>
  );
}

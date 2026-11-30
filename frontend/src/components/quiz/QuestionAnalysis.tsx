import CheckCircleOutline from '@mui/icons-material/CheckCircleOutline';
import WarningAmberOutlined from '@mui/icons-material/WarningAmberOutlined';
import { Box, Paper, Stack, Typography } from '@mui/material';
import { formatPercent, plural, QUESTION_TYPE_LABELS } from '../../lib/format';
import type { QuestionAlert, QuestionStat } from '../../types/quiz';

const ALERTS: Record<QuestionAlert, { label: string; advice: string }> = {
  TOO_EASY: {
    label: 'Très facile',
    advice: 'Presque tout le monde a juste : la question ne vérifie plus grand-chose. Gardez-la pour mettre en confiance, ou relevez le niveau.',
  },
  TOO_HARD: {
    label: 'Très difficile',
    advice: 'Peu de bonnes réponses : vérifiez que la leçon couvre ce point et que l’énoncé est clair.',
  },
  STRONG_DISTRACTOR: {
    label: 'Mauvaise réponse très choisie',
    advice: 'Une mauvaise réponse attire autant ou plus que la bonne : elle révèle une confusion à lever dans la leçon, ou une formulation ambiguë.',
  },
  NOT_DISCRIMINATING: {
    label: 'Ne départage pas',
    advice: 'Les apprenants qui réussissent le quiz n’y répondent pas mieux que les autres : la réponse tient peut-être au hasard ou à un détail.',
  },
};

/** -1 to 1, shown with a sign and a comma: "+0,45". */
function formatIndex(value: number): string {
  const text = Math.abs(value).toFixed(2).replace('.', ',');
  return value < 0 ? `−${text}` : `+${text}`;
}

function indexMeaning(value: number): string {
  if (value >= 0.3) return 'départage bien';
  if (value >= 0.1) return 'départage un peu';
  if (value > -0.1) return 'ne départage pas';
  return 'mieux réussie par ceux qui ont les moins bons scores';
}

/**
 * Item analysis of a quiz for its trainer: per question, the share of correct answers, how often each answer was
 * chosen, the discrimination index and what deserves attention. No ranking of learners: only questions are judged.
 */
export function QuestionAnalysis({ questions, attemptCount, analysisFrom }: { questions: QuestionStat[]; attemptCount: number; analysisFrom: number }) {
  const flagged = questions.filter((q) => q.alerts.length > 0).length;
  return (
    <Box component="section" aria-labelledby="question-analysis" sx={{ mb: 4 }}>
      <Typography variant="h4" component="h2" id="question-analysis" sx={{ mb: 0.5 }}>
        Analyse des questions
      </Typography>
      <Typography color="text.secondary" sx={{ mb: 2, maxWidth: 760 }}>
        Pour chaque question : la part de bonnes réponses et les réponses choisies.{' '}
        {attemptCount < analysisFrom
          ? `L’indice de discrimination et les alertes s’affichent à partir de ${analysisFrom} tentatives notées (${attemptCount} pour le moment).`
          : flagged === 0
            ? 'Aucune question ne demande d’attention particulière.'
            : `${plural(flagged, 'question')} à revoir sur ${questions.length}.`}
      </Typography>
      <Stack component="ol" spacing={2} sx={{ listStyle: 'none', m: 0, p: 0 }}>
        {questions.map((q, index) => (
          <Paper component="li" variant="outlined" key={q.questionId} sx={{ p: { xs: 2, sm: 2.5 } }} data-testid="question-stat">
            <Stack direction="row" spacing={2} sx={{ justifyContent: 'space-between', alignItems: 'flex-start' }}>
              <Typography component="h3" sx={{ fontWeight: 600, minWidth: 0, overflowWrap: 'anywhere' }}>
                <Box component="span" sx={{ color: 'text.secondary', mr: 1, fontWeight: 400 }}>
                  Q{index + 1}
                </Box>
                {q.text}
              </Typography>
              <Box sx={{ textAlign: 'right', flexShrink: 0 }}>
                <Typography sx={{ fontWeight: 700, whiteSpace: 'nowrap' }}>{q.successRate === null ? '–' : formatPercent(q.successRate)}</Typography>
                <Typography variant="body2" color="text.secondary" sx={{ whiteSpace: 'nowrap' }}>
                  de réussite
                </Typography>
              </Box>
            </Stack>
            <Typography variant="body2" color="text.secondary" sx={{ mb: 1.5 }}>
              {QUESTION_TYPE_LABELS[q.type]} · {plural(q.answers, 'réponse')}
              {q.discrimination !== null && (
                <>
                  {' '}
                  · indice de discrimination {formatIndex(q.discrimination)} ({indexMeaning(q.discrimination)})
                </>
              )}
            </Typography>

            <Stack component="ul" spacing={1} sx={{ listStyle: 'none', m: 0, p: 0 }} aria-label={`Réponses choisies, question ${index + 1}`}>
              {q.choices.map((c) => (
                <Box component="li" key={c.choiceId}>
                  <Stack direction="row" spacing={1.5} sx={{ justifyContent: 'space-between', alignItems: 'baseline', mb: 0.25 }}>
                    <Typography variant="body2" sx={{ minWidth: 0, overflowWrap: 'anywhere', fontWeight: c.correct ? 600 : 400 }}>
                      {c.correct && <CheckCircleOutline sx={{ fontSize: 16, mr: 0.5, verticalAlign: 'text-bottom', color: 'success.main' }} aria-hidden />}
                      {c.text}
                      {c.correct && (
                        <Box component="span" sx={{ color: 'text.secondary', fontWeight: 400 }}>
                          {' '}
                          (bonne réponse)
                        </Box>
                      )}
                    </Typography>
                    <Typography variant="body2" sx={{ whiteSpace: 'nowrap', flexShrink: 0 }}>
                      {formatPercent(c.share)} <Box component="span" sx={{ color: 'text.secondary' }}>({c.picked})</Box>
                    </Typography>
                  </Stack>
                  <Box aria-hidden sx={{ height: 6, borderRadius: 3, bgcolor: 'action.hover', overflow: 'hidden' }}>
                    <Box sx={{ height: '100%', width: `${Math.min(100, c.share)}%`, borderRadius: 3, bgcolor: c.correct ? 'success.main' : 'text.disabled' }} />
                  </Box>
                </Box>
              ))}
            </Stack>

            {q.alerts.length > 0 && (
              <Stack component="ul" spacing={1} sx={{ listStyle: 'none', m: 0, mt: 2, p: 0 }} data-testid="question-alerts">
                {q.alerts.map((alert) => (
                  <Stack component="li" key={alert} direction="row" spacing={1} sx={{ alignItems: 'flex-start' }}>
                    <WarningAmberOutlined sx={{ fontSize: 20, color: 'warning.main', mt: '1px' }} aria-hidden />
                    <Typography variant="body2">
                      <Box component="strong" sx={{ fontWeight: 600 }}>
                        {ALERTS[alert].label}.
                      </Box>{' '}
                      {ALERTS[alert].advice}
                    </Typography>
                  </Stack>
                ))}
              </Stack>
            )}
          </Paper>
        ))}
      </Stack>
    </Box>
  );
}

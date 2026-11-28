import ArrowBack from '@mui/icons-material/ArrowBack';
import Close from '@mui/icons-material/Close';
import PeopleAltOutlined from '@mui/icons-material/PeopleAltOutlined';
import {
  Alert,
  Box,
  Button,
  Chip,
  Container,
  LinearProgress,
  Link,
  Paper,
  Stack,
  TextField,
  Typography,
} from '@mui/material';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { QRCodeSVG } from 'qrcode.react';
import { useState } from 'react';
import { Link as RouterLink, useParams } from 'react-router-dom';
import { parseApiError } from '../../api/client';
import { CHOICE_LETTERS, liveApi, type LiveHostView } from '../../api/live';
import { ErrorState, Loading } from '../../components/QueryState';
import { LiveChoiceBars } from '../../components/live/LiveChoiceBars';
import { plural } from '../../lib/format';
import { useSubscription } from '../../realtime/RealtimeProvider';
import { tokens } from '../../theme/theme';

const BASE_KEY = 'learnhub.live.base';
const isLocal = (url: string) => /\/\/(localhost|127\.0\.0\.1|\[::1\])(:|\/|$)/.test(url);

function storedBase(): string {
  try {
    return localStorage.getItem(BASE_KEY) || window.location.origin;
  } catch {
    return window.location.origin;
  }
}

/**
 * The trainer's screen for a live quiz, made to be projected: the code and QR code to join, who is in,
 * then each question, how many answered, and the class's answers once revealed. No ranking.
 */
export function LiveHostPage() {
  const { code = '' } = useParams();
  const queryClient = useQueryClient();
  const session = useQuery({ queryKey: ['live-host', code], queryFn: () => liveApi.host(code), refetchInterval: 4_000, retry: false });
  // Instant refresh when a phone joins or answers; the interval above is the fallback
  useSubscription(`/topic/live/${code}`, () => void session.refetch());

  const update = (data: LiveHostView) => queryClient.setQueryData(['live-host', code], data);
  const action = useMutation({
    mutationFn: (run: () => Promise<LiveHostView>) => run(),
    onSuccess: update,
  });

  if (session.isLoading) return <Shell><Loading /></Shell>;
  if (session.isError || !session.data)
    return (
      <Shell>
        <ErrorState error={session.error} onRetry={() => session.refetch()} />
      </Shell>
    );
  const s = session.data;
  const busy = action.isPending;

  return (
    <Shell title={s.quizTitle} quizId={s.quizId} code={s.state === 'LOBBY' ? null : s.code}>
      {action.isError && (
        <Alert severity="error" sx={{ mb: 2 }}>
          {parseApiError(action.error).message}
        </Alert>
      )}

      {s.state === 'LOBBY' && (
        <Lobby session={s} busy={busy} onStart={() => action.mutate(() => liveApi.next(code))} onRemove={(id) => action.mutate(() => liveApi.remove(code, id))} />
      )}

      {(s.state === 'QUESTION' || s.state === 'REVEAL') && s.question && (
        <Box>
          <Typography sx={{ color: 'text.secondary', fontWeight: 600, mb: 1 }}>
            Question {s.questionIndex + 1} sur {s.questionCount}
            {s.question.type === 'MULTIPLE_CHOICE' && ' · plusieurs réponses possibles'}
          </Typography>
          <Typography variant="h2" component="h1" sx={{ mb: 3, fontSize: { xs: '1.8rem', md: '2.6rem' } }}>
            {s.question.text}
          </Typography>

          {s.state === 'QUESTION' ? (
            <>
              <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1fr 1fr' }, gap: 2, mb: 3 }}>
                {s.question.choices.map((c, i) => (
                  <Paper key={c.id} variant="outlined" sx={{ p: 2.5, display: 'flex', gap: 2, alignItems: 'center' }}>
                    <Box
                      sx={{ width: 44, height: 44, borderRadius: '50%', display: 'grid', placeItems: 'center', bgcolor: 'primary.main', color: 'primary.contrastText', fontWeight: 700, fontSize: '1.3rem', flexShrink: 0 }}
                    >
                      {CHOICE_LETTERS[i]}
                    </Box>
                    <Typography sx={{ fontSize: '1.4rem', overflowWrap: 'anywhere' }}>{c.text}</Typography>
                  </Paper>
                ))}
              </Box>
              <Box role="status" sx={{ mb: 3 }}>
                <Typography sx={{ fontSize: '1.25rem', mb: 1 }}>
                  <strong>{s.answered}</strong> sur {plural(s.participants.length, 'participant')} {s.answered > 1 ? 'ont' : 'a'} répondu
                </Typography>
                <LinearProgress
                  variant="determinate"
                  value={s.participants.length === 0 ? 0 : (s.answered / s.participants.length) * 100}
                  sx={{ height: 12, borderRadius: 6, maxWidth: 600 }}
                  aria-hidden
                />
              </Box>
              <Button size="large" variant="contained" disabled={busy} onClick={() => action.mutate(() => liveApi.reveal(code))} data-testid="live-reveal">
                Afficher les réponses
              </Button>
            </>
          ) : (
            <>
              <Box sx={{ mb: 3 }} data-testid="live-results">
                <LiveChoiceBars choices={s.question.choices} large />
              </Box>
              {s.question.explanation && (
                <Alert severity="info" sx={{ mb: 3, fontSize: '1.1rem' }}>
                  {s.question.explanation}
                </Alert>
              )}
              <Stack direction="row" spacing={2}>
                <Button size="large" variant="contained" disabled={busy} onClick={() => action.mutate(() => liveApi.next(code))} data-testid="live-next">
                  {s.questionIndex + 1 < s.questionCount ? 'Question suivante' : 'Voir le bilan'}
                </Button>
                {s.questionIndex + 1 < s.questionCount && (
                  <Button size="large" disabled={busy} onClick={() => action.mutate(() => liveApi.end(code))}>
                    Terminer maintenant
                  </Button>
                )}
              </Stack>
            </>
          )}
        </Box>
      )}

      {s.state === 'ENDED' && (
        <Box>
          <Typography variant="h2" component="h1" sx={{ mb: 1 }}>
            Bilan de la classe
          </Typography>
          <Typography color="text.secondary" sx={{ mb: 3 }}>
            Part de réponses justes à chaque question. Pas de classement : l'objectif est de voir ce qui est compris et ce qui
            mérite d'être repris.
          </Typography>
          <Stack component="ol" spacing={2} sx={{ listStyle: 'none', p: 0, m: 0, mb: 3 }} data-testid="live-summary">
            {s.summary.map((q) => {
              const share = q.answered === 0 ? 0 : Math.round((q.correct / q.answered) * 100);
              return (
                <Paper component="li" key={q.index} variant="outlined" sx={{ p: 2 }}>
                  <Typography sx={{ fontWeight: 600, mb: 1 }}>
                    {q.index + 1}. {q.text}
                  </Typography>
                  <Stack direction="row" spacing={2} sx={{ alignItems: 'center' }}>
                    <LinearProgress
                      variant="determinate"
                      value={share}
                      aria-hidden
                      color={share >= 70 ? 'success' : share >= 40 ? 'warning' : 'error'}
                      sx={{ flex: 1, height: 10, borderRadius: 5 }}
                    />
                    <Typography sx={{ minWidth: 190, textAlign: 'right' }}>
                      {share} % de réponses justes ({q.correct}/{q.answered})
                    </Typography>
                  </Stack>
                </Paper>
              );
            })}
          </Stack>
          <Button variant="contained" component={RouterLink} to={`/studio/quizzes/${s.quizId}`}>
            Retour au quiz
          </Button>
        </Box>
      )}
    </Shell>
  );
}

function Lobby({ session, busy, onStart, onRemove }: { session: LiveHostView; busy: boolean; onStart: () => void; onRemove: (id: string) => void }) {
  const [base, setBase] = useState(storedBase);
  const joinUrl = `${base.replace(/\/+$/, '')}/live/${session.code}`;
  const saveBase = (value: string) => {
    setBase(value);
    try {
      localStorage.setItem(BASE_KEY, value);
    } catch {
      /* not remembered: fine */
    }
  };

  return (
    <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1.1fr 1fr' }, gap: 4, alignItems: 'start' }}>
      <Paper variant="outlined" sx={{ p: { xs: 2.5, md: 4 }, textAlign: 'center' }}>
        <Typography variant="h3" component="h1" sx={{ mb: 1 }}>
          Rejoignez le quiz
        </Typography>
        <Typography color="text.secondary" sx={{ mb: 2, fontSize: '1.1rem' }}>
          Scannez le code avec votre téléphone, ou ouvrez <strong>{base.replace(/^https?:\/\//, '')}/live</strong> et saisissez :
        </Typography>
        <Typography
          data-testid="live-code"
          aria-label={`Code : ${session.code.split('').join(' ')}`}
          sx={{ fontFamily: '"Bricolage Grotesque", sans-serif', fontWeight: 700, fontSize: { xs: '3rem', md: '4.5rem' }, letterSpacing: '0.12em', lineHeight: 1.1, mb: 2 }}
        >
          {session.code.slice(0, 3)} {session.code.slice(3)}
        </Typography>
        <Box sx={{ display: 'inline-block', p: 2, bgcolor: '#FFFFFF', borderRadius: 2, border: 1, borderColor: 'divider' }}>
          <QRCodeSVG value={joinUrl} size={220} fgColor={tokens.ink} title={`QR code vers ${joinUrl}`} />
        </Box>
        {isLocal(base) && (
          <Alert severity="warning" sx={{ mt: 2, textAlign: 'left' }}>
            Les téléphones ne peuvent pas ouvrir « localhost » : c'est leur propre appareil. Indiquez l'adresse de ce PC sur le
            réseau (Windows : commande <code>ipconfig</code>, ligne « Adresse IPv4 »), par exemple http://192.168.1.20:3000. Le PC et
            les téléphones doivent être sur le même Wi-Fi.
          </Alert>
        )}
        <TextField
          label="Adresse de la plateforme pour les téléphones"
          value={base}
          onChange={(e) => saveBase(e.target.value)}
          size="small"
          fullWidth
          sx={{ mt: 2 }}
          slotProps={{ htmlInput: { inputMode: 'url', spellCheck: false } }}
        />
      </Paper>

      <Box>
        <Stack direction="row" spacing={1} sx={{ alignItems: 'center', mb: 2 }}>
          <PeopleAltOutlined color="primary" aria-hidden />
          <Typography variant="h4" component="h2" data-testid="live-participant-count">
            <span role="status">{plural(session.participants.length, 'participant')}</span>
          </Typography>
        </Stack>
        {session.participants.length === 0 ? (
          <Typography color="text.secondary" sx={{ mb: 3 }}>
            Les pseudos apparaîtront ici dès que les participants rejoindront.
          </Typography>
        ) : (
          <Stack direction="row" useFlexGap spacing={1} sx={{ flexWrap: 'wrap', mb: 3 }} component="ul" aria-label="Participants" style={{ listStyle: 'none', padding: 0, margin: '0 0 24px' }}>
            {session.participants.map((p) => (
              <li key={p.id}>
                <Chip
                  label={p.nickname}
                  onDelete={() => onRemove(p.id)}
                  deleteIcon={<Close aria-label={`Retirer ${p.nickname}`} />}
                  sx={{ fontSize: '1rem', height: 36 }}
                />
              </li>
            ))}
          </Stack>
        )}
        <Button size="large" variant="contained" onClick={onStart} disabled={busy} data-testid="live-start">
          Commencer · {plural(session.questionCount, 'question')}
        </Button>
        <Typography variant="body2" color="text.secondary" sx={{ mt: 2 }}>
          Les participants n'ont pas besoin de compte. Aucun point ni classement : chacun voit s'il a juste, et la classe voit la
          répartition des réponses.
        </Typography>
      </Box>
    </Box>
  );
}

function Shell({ children, title, quizId, code }: { children: React.ReactNode; title?: string; quizId?: number; code?: string | null }) {
  return (
    <Box sx={{ minHeight: '100vh', bgcolor: 'background.default' }}>
      <Box component="header" sx={{ borderBottom: 1, borderColor: 'divider', bgcolor: 'background.paper' }}>
        <Container maxWidth="lg" sx={{ display: 'flex', alignItems: 'center', gap: 2, py: 1.5 }}>
          {quizId ? (
            <Link component={RouterLink} to={`/studio/quizzes/${quizId}`} sx={{ display: 'inline-flex', alignItems: 'center', gap: 0.5 }}>
              <ArrowBack fontSize="small" /> Quitter
            </Link>
          ) : (
            <Link component={RouterLink} to="/studio">
              Mes formations
            </Link>
          )}
          <Typography sx={{ fontWeight: 700, flex: 1, minWidth: 0 }} noWrap>
            {title ? `Quiz en direct · ${title}` : 'Quiz en direct'}
          </Typography>
          {code && (
            <Typography sx={{ fontWeight: 700 }} aria-label={`Code de la session : ${code.split('').join(' ')}`}>
              Code {code.slice(0, 3)} {code.slice(3)}
            </Typography>
          )}
        </Container>
      </Box>
      <Container component="main" maxWidth="lg" sx={{ py: { xs: 3, md: 5 } }}>
        {children}
      </Container>
    </Box>
  );
}

import { useTranslation } from 'react-i18next';
import CheckBox from '@mui/icons-material/CheckBox';
import CheckBoxOutlineBlank from '@mui/icons-material/CheckBoxOutlineBlank';
import CheckCircle from '@mui/icons-material/CheckCircle';
import HighlightOff from '@mui/icons-material/HighlightOff';
import HourglassEmpty from '@mui/icons-material/HourglassEmpty';
import { Alert, Box, Button, Container, Link, Paper, Stack, TextField, Typography } from '@mui/material';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState, type ReactNode } from 'react';
import { Link as RouterLink, useParams } from 'react-router-dom';
import { parseApiError } from '../../api/client';
import { CHOICE_LETTERS, liveApi, type LivePlayerView } from '../../api/live';
import { Loading } from '../../components/QueryState';
import { LanguageMenu } from '../../components/LanguageMenu';
import { LiveChoiceBars } from '../../components/live/LiveChoiceBars';
import { tokens } from '../../theme/theme';

type Seat = { participantId: string; nickname: string };

const seatKey = (code: string) => `learnhub.live.${code}`;
function readSeat(code: string): Seat | null {
  try {
    const raw = localStorage.getItem(seatKey(code));
    return raw ? (JSON.parse(raw) as Seat) : null;
  } catch {
    return null;
  }
}
function writeSeat(code: string, seat: Seat | null) {
  try {
    if (seat) localStorage.setItem(seatKey(code), JSON.stringify(seat));
    else localStorage.removeItem(seatKey(code));
  } catch {
    /* kept in memory only */
  }
}

/** /live/:code on a phone: pick a nickname, then answer each question as the trainer opens it. */
export function LivePlayPage() {
  const { t } = useTranslation();
  const { code = '' } = useParams();
  const queryClient = useQueryClient();
  const [seat, setSeat] = useState<Seat | null>(() => readSeat(code));
  const view = useQuery({
    queryKey: ['live-play', code, seat?.participantId ?? null],
    queryFn: () => liveApi.play(code, seat?.participantId ?? null),
    // Phones follow the class by asking every second and a half: no account, no WebSocket to open
    refetchInterval: (query) => (query.state.data?.state === 'ENDED' || query.state.error ? false : 1_500),
    retry: false,
  });

  if (view.isLoading) return <LiveShell><Loading /></LiveShell>;
  if (view.isError || !view.data)
    return (
      <LiveShell>
        <Alert severity="error" sx={{ mb: 2 }}>
          {parseApiError(view.error).message}
        </Alert>
        <Link component={RouterLink} to="/live">
          {t("Saisir un autre code")}
        </Link>
      </LiveShell>
    );
  const s = view.data;

  // Removed by the trainer, or an old seat from a previous session: ask for a nickname again
  if (!s.joined) {
    return (
      <LiveShell title={s.quizTitle}>
        <JoinForm
          code={code}
          view={s}
          onJoined={(joined) => {
            writeSeat(code, joined);
            setSeat(joined);
          }}
        />
      </LiveShell>
    );
  }

  return (
    <LiveShell title={s.quizTitle} nickname={s.nickname}>
      {s.state === 'LOBBY' && (
        <Waiting title={t('Bienvenue, {{name}} !', { name: s.nickname })}>
          {t('Vous êtes dans la salle avec {{count}} autre participant. Le quiz commence dès que le formateur le lance.', { count: s.participantCount - 1 })}
        </Waiting>
      )}
      {s.state === 'QUESTION' && s.question && (
        <AnswerForm
          key={s.questionIndex}
          view={s}
          onAnswer={(choiceIds) => liveApi.answer(code, seat?.participantId ?? '', s.questionIndex, choiceIds)}
          onAnswered={(data) => queryClient.setQueryData(['live-play', code, seat?.participantId ?? null], data)}
        />
      )}
      {s.state === 'REVEAL' && s.question && <Revealed view={s} />}
      {s.state === 'ENDED' && (
        <Waiting title={t("Merci d'avoir participé !")} done>
          {t("Le quiz est terminé. Le formateur affiche le bilan de la classe.")}
        </Waiting>
      )}
    </LiveShell>
  );
}

function JoinForm({ code, view, onJoined }: { code: string; view: LivePlayerView; onJoined: (seat: Seat) => void }) {
  const { t } = useTranslation();
  const [nickname, setNickname] = useState('');
  const join = useMutation({ mutationFn: () => liveApi.join(code, nickname), onSuccess: onJoined });
  if (view.state === 'ENDED') {
    return <Waiting title={t("Cette session est terminée")} done>{t("Demandez le nouveau code au formateur.")}</Waiting>;
  }
  return (
    <Paper variant="outlined" sx={{ p: 3 }}>
      <Typography variant="h3" component="h1" sx={{ mb: 1 }}>
        {t("Choisissez un pseudo")}
      </Typography>
      <Typography color="text.secondary" sx={{ mb: 3 }}>
        {t("Il s'affiche au tableau pendant l'attente. Vos réponses restent anonymes : seul le nombre de réponses par choix est montré.")}
      </Typography>
      <Box
        component="form"
        onSubmit={(e) => {
          e.preventDefault();
          if (nickname.trim()) join.mutate();
        }}
      >
        <TextField
          label={t("Pseudo")}
          value={nickname}
          onChange={(e) => setNickname(e.target.value)}
          fullWidth
          autoFocus
          slotProps={{ htmlInput: { maxLength: 20, autoComplete: 'nickname' } }}
          data-testid="live-nickname"
        />
        {join.isError && (
          <Alert severity="error" sx={{ mt: 2 }}>
            {parseApiError(join.error).message}
          </Alert>
        )}
        <Button type="submit" variant="contained" size="large" fullWidth disabled={!nickname.trim() || join.isPending} sx={{ mt: 2 }} data-testid="live-join">
          {t("Entrer dans la salle")}
        </Button>
      </Box>
    </Paper>
  );
}

function AnswerForm({
  view,
  onAnswer,
  onAnswered,
}: {
  view: LivePlayerView;
  onAnswer: (choiceIds: number[]) => Promise<LivePlayerView>;
  onAnswered: (view: LivePlayerView) => void;
}) {
  const { t } = useTranslation();
  const question = view.question!;
  const multiple = question.type === 'MULTIPLE_CHOICE';
  const [picked, setPicked] = useState<number[]>(view.myChoiceIds);
  const send = useMutation({ mutationFn: onAnswer, onSuccess: onAnswered });
  const sent = view.myChoiceIds;

  return (
    <Box>
      <Typography color="text.secondary" sx={{ fontWeight: 600, mb: 0.5 }}>
        {t('Question {{n}} sur {{total}}', { n: view.questionIndex + 1, total: view.questionCount })}
      </Typography>
      <Typography variant="h4" component="h1" sx={{ mb: 2 }}>
        {question.text}
      </Typography>
      {multiple && (
        <Typography color="text.secondary" sx={{ mb: 1.5 }}>
          {t("Plusieurs réponses possibles : cochez-les puis envoyez.")}
        </Typography>
      )}
      <Stack spacing={1.5} role={multiple ? 'group' : undefined} aria-label={multiple ? 'Réponses' : undefined}>
        {question.choices.map((c, i) => {
          const chosen = multiple ? picked.includes(c.id) : sent.includes(c.id);
          return (
            <Button
              key={c.id}
              variant={chosen ? 'contained' : 'outlined'}
              size="large"
              disabled={send.isPending}
              aria-pressed={chosen}
              onClick={() => {
                if (multiple) setPicked((p) => (p.includes(c.id) ? p.filter((x) => x !== c.id) : [...p, c.id]));
                else send.mutate([c.id]);
              }}
              startIcon={
                multiple ? (
                  chosen ? <CheckBox aria-hidden /> : <CheckBoxOutlineBlank aria-hidden />
                ) : (
                  <Box component="span" sx={{ fontWeight: 700, width: '1.4em' }}>
                    {CHOICE_LETTERS[i]}
                  </Box>
                )
              }
              sx={{ justifyContent: 'flex-start', textAlign: 'left', py: 1.75, fontSize: '1.1rem', textTransform: 'none' }}
              data-testid="live-choice"
            >
              {c.text}
            </Button>
          );
        })}
      </Stack>
      {multiple && (
        <Button
          variant="contained"
          color="secondary"
          size="large"
          fullWidth
          sx={{ mt: 2 }}
          disabled={picked.length === 0 || send.isPending}
          onClick={() => send.mutate(picked)}
        >
          {t("Envoyer ma réponse")}
        </Button>
      )}
      <Box role="status" sx={{ mt: 2, minHeight: 24 }}>
        {send.isError ? (
          <Alert severity="error">{parseApiError(send.error).message}</Alert>
        ) : (
          sent.length > 0 && (
            <Typography color="success.main" sx={{ fontWeight: 600 }}>
              {t("Réponse envoyée. Vous pouvez changer d'avis jusqu'à ce que le formateur affiche les réponses.")}
            </Typography>
          )
        )}
      </Box>
    </Box>
  );
}

function Revealed({ view }: { view: LivePlayerView }) {
  const { t } = useTranslation();
  const question = view.question!;
  const result = view.myResult;
  const banner =
    result === 'CORRECT'
      ? { icon: <CheckCircle />, text: t('Bonne réponse !'), color: 'success.main' }
      : result === 'WRONG'
        ? { icon: <HighlightOff />, text: t('Pas tout à fait.'), color: 'error.main' }
        : { icon: <HourglassEmpty />, text: t('Pas de réponse à cette question.'), color: 'text.secondary' };
  return (
    <Box>
      <Stack direction="row" spacing={1} role="status" sx={{ alignItems: 'center', color: banner.color, mb: 2 }} data-testid="live-my-result">
        <Box aria-hidden sx={{ display: 'inline-flex', '& svg': { fontSize: '2rem' } }}>
          {banner.icon}
        </Box>
        <Typography variant="h4" component="h1" sx={{ color: 'inherit' }}>
          {banner.text}
        </Typography>
      </Stack>
      <Typography sx={{ fontWeight: 600, mb: 1.5 }}>{question.text}</Typography>
      <LiveChoiceBars choices={question.choices} mine={view.myChoiceIds} />
      {question.explanation && (
        <Alert severity="info" sx={{ mt: 2 }}>
          {question.explanation}
        </Alert>
      )}
      <Typography color="text.secondary" sx={{ mt: 2 }}>
        {t("La question suivante s'affichera ici automatiquement.")}
      </Typography>
    </Box>
  );
}

function Waiting({ title, children, done = false }: { title: string; children: ReactNode; done?: boolean }) {
  return (
    <Paper variant="outlined" sx={{ p: 3, textAlign: 'center' }}>
      {!done && (
        <Box
          aria-hidden
          sx={{
            width: 14,
            height: 14,
            borderRadius: '50%',
            bgcolor: 'success.main',
            mx: 'auto',
            mb: 2,
            animation: 'livePulse 1.6s ease-in-out infinite',
            '@keyframes livePulse': { '0%, 100%': { opacity: 1, transform: 'scale(1)' }, '50%': { opacity: 0.4, transform: 'scale(0.8)' } },
            '@media (prefers-reduced-motion: reduce)': { animation: 'none' },
          }}
        />
      )}
      <Typography variant="h4" component="h1" sx={{ mb: 1 }}>
        {title}
      </Typography>
      <Typography color="text.secondary">{children}</Typography>
    </Paper>
  );
}

/** Minimal frame for phones: no menu, no account. */
export function LiveShell({ children, title, nickname }: { children: ReactNode; title?: string; nickname?: string | null }) {
  const { t } = useTranslation();
  return (
    <Box sx={{ minHeight: '100vh', bgcolor: 'background.default' }}>
      <Box component="header" sx={{ bgcolor: tokens.ink, color: '#F4F7F6' }}>
        <Container maxWidth="sm" sx={{ display: 'flex', alignItems: 'center', gap: 1.5, py: 1.5 }}>
          <Typography sx={{ fontWeight: 700 }}>LearnHub</Typography>
          <Typography sx={{ opacity: 0.8, flex: 1, minWidth: 0 }} noWrap>
            {title ? `· ${title}` : t('· Quiz en direct')}
          </Typography>
          <LanguageMenu />
          {nickname && (
            <Typography sx={{ fontWeight: 600, color: tokens.saffron }} noWrap>
              {nickname}
            </Typography>
          )}
        </Container>
      </Box>
      <Container component="main" maxWidth="sm" sx={{ py: 3 }}>
        {children}
      </Container>
    </Box>
  );
}

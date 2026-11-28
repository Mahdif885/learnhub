import AutoAwesome from '@mui/icons-material/AutoAwesome';
import ChevronLeft from '@mui/icons-material/ChevronLeft';
import ChevronRight from '@mui/icons-material/ChevronRight';
import Refresh from '@mui/icons-material/Refresh';
import Shuffle from '@mui/icons-material/Shuffle';
import { Alert, Box, Button, IconButton, LinearProgress, Paper, Stack, Tooltip, Typography } from '@mui/material';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useEffect, useState } from 'react';
import { parseApiError } from '../../api/client';
import { studyAidApi, type Flashcard, type StudyAid } from '../../api/studyAids';
import { formatRelative } from '../../lib/format';
import { tokens } from '../../theme/theme';
import { ErrorState, Loading } from '../QueryState';

/**
 * "Révision" tab: an AI summary of the lesson, its key points and flashcards. Generated once for the lesson
 * and shared by every learner; refreshed on demand when the lesson has changed since.
 */
export function LessonStudyAid({ lessonId }: { lessonId: number }) {
  const queryClient = useQueryClient();
  const aid = useQuery({ queryKey: ['study-aid', lessonId], queryFn: () => studyAidApi.get(lessonId) });
  const generate = useMutation({
    mutationFn: () => studyAidApi.generate(lessonId),
    onSuccess: (data) => queryClient.setQueryData(['study-aid', lessonId], data),
  });
  const [elapsed, setElapsed] = useState(0);
  useEffect(() => {
    if (!generate.isPending) return;
    const started = Date.now();
    const timer = window.setInterval(() => setElapsed(Math.round((Date.now() - started) / 1000)), 1000);
    return () => window.clearInterval(timer);
  }, [generate.isPending]);

  if (aid.isLoading) return <Loading />;
  if (aid.isError) return <ErrorState error={aid.error} onRetry={() => aid.refetch()} />;
  if (!aid.data) return null;
  const data = aid.data;
  const start = () => {
    setElapsed(0);
    generate.mutate();
  };

  const pending = generate.isPending && (
    <Box role="status" sx={{ mt: 2 }}>
      <LinearProgress sx={{ mb: 1 }} />
      <Typography variant="body2" color="text.secondary">
        Lecture de la leçon et rédaction des fiches… {elapsed} s. Avec le modèle local, comptez une minute environ.
      </Typography>
    </Box>
  );
  const error = generate.isError && (
    <Alert severity="error" sx={{ mt: 2 }}>
      {parseApiError(generate.error).message}
    </Alert>
  );

  if (!data.available) {
    return (
      <Paper variant="outlined" sx={{ p: { xs: 2.5, sm: 3 } }}>
        <Stack direction="row" spacing={1.5} sx={{ alignItems: 'flex-start' }}>
          <AutoAwesome color="primary" aria-hidden sx={{ mt: 0.25 }} />
          <Box>
            <Typography variant="h5" component="h2" sx={{ mb: 0.5 }}>
              Résumé et fiches de révision
            </Typography>
            <Typography color="text.secondary" sx={{ mb: 2 }}>
              {data.canGenerate
                ? "L'IA lit cette leçon et en tire un résumé, les points à retenir et des fiches question-réponse pour vous tester."
                : "Cette leçon n'a pas assez de texte pour en tirer des fiches (une vidéo sans transcription, par exemple)."}
            </Typography>
            {data.canGenerate && (
              <Button variant="contained" startIcon={<AutoAwesome />} onClick={start} disabled={generate.isPending} data-testid="generate-study-aid">
                Créer le résumé et les fiches
              </Button>
            )}
            {pending}
            {error}
          </Box>
        </Stack>
      </Paper>
    );
  }

  return (
    <Box data-testid="study-aid">
      {data.stale && (
        <Alert
          severity="info"
          sx={{ mb: 2 }}
          action={
            data.canGenerate && (
              <Button color="inherit" size="small" startIcon={<Refresh />} onClick={start} disabled={generate.isPending}>
                Mettre à jour
              </Button>
            )
          }
        >
          La leçon a été modifiée depuis la création de ces fiches.
        </Alert>
      )}
      {pending}
      {error}

      <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1fr 1fr' }, gap: 3, mt: data.stale || generate.isPending ? 2 : 0 }}>
        <Paper variant="outlined" component="section" aria-labelledby="study-summary" sx={{ p: { xs: 2, sm: 2.5 } }}>
          <Typography id="study-summary" variant="h5" component="h2" sx={{ mb: 1 }}>
            En résumé
          </Typography>
          <Typography sx={{ mb: 2, whiteSpace: 'pre-line' }}>{data.summary}</Typography>
          {data.keyPoints.length > 0 && (
            <>
              <Typography variant="h6" component="h3" sx={{ mb: 0.5 }}>
                À retenir
              </Typography>
              <Box component="ul" sx={{ m: 0, pl: 2.5, '& li': { mb: 0.5 }, '& li::marker': { color: tokens.saffron } }}>
                {data.keyPoints.map((point) => (
                  <li key={point}>
                    <Typography>{point}</Typography>
                  </li>
                ))}
              </Box>
            </>
          )}
        </Paper>
        <FlashcardDeck key={data.generatedAt ?? ''} cards={data.flashcards} />
      </Box>
      <Typography variant="body2" color="text.secondary" sx={{ mt: 1.5 }}>
        Rédigé par une IA{data.model ? ` (${data.model})` : ''} à partir de la leçon
        {data.generatedAt ? `, ${formatRelative(data.generatedAt)}` : ''}. Vérifiez en cas de doute : la leçon fait foi.
      </Typography>
    </Box>
  );
}

function FlashcardDeck({ cards }: { cards: StudyAid['flashcards'] }) {
  const [order, setOrder] = useState<Flashcard[]>(cards);
  const [index, setIndex] = useState(0);
  const [flipped, setFlipped] = useState(false);
  const card = order[index];
  if (!card) return null;

  const go = (next: number) => {
    setIndex((next + order.length) % order.length);
    setFlipped(false);
  };
  const shuffle = () => {
    const copy = [...order];
    for (let i = copy.length - 1; i > 0; i--) {
      const j = Math.floor(Math.random() * (i + 1));
      [copy[i], copy[j]] = [copy[j], copy[i]];
    }
    setOrder(copy);
    setIndex(0);
    setFlipped(false);
  };

  return (
    <Paper variant="outlined" component="section" aria-labelledby="study-cards" sx={{ p: { xs: 2, sm: 2.5 }, display: 'flex', flexDirection: 'column' }}>
      <Stack direction="row" sx={{ alignItems: 'center', mb: 1.5 }}>
        <Typography id="study-cards" variant="h5" component="h2" sx={{ flex: 1 }}>
          Fiches
        </Typography>
        <Tooltip title="Mélanger les fiches">
          <IconButton onClick={shuffle} aria-label="Mélanger les fiches">
            <Shuffle />
          </IconButton>
        </Tooltip>
      </Stack>

      <Box
        component="button"
        type="button"
        onClick={() => setFlipped((f) => !f)}
        aria-label={flipped ? `Réponse : ${card.answer}. Retourner vers la question` : `Question : ${card.question}. Retourner pour voir la réponse`}
        data-testid="flashcard"
        sx={{
          flex: 1,
          minHeight: 190,
          p: 0,
          border: 0,
          bgcolor: 'transparent',
          cursor: 'pointer',
          perspective: '1000px',
          font: 'inherit',
          color: 'inherit',
          borderRadius: 2,
          '&:focus-visible': { outline: (t) => `3px solid ${t.palette.primary.main}`, outlineOffset: 3 },
        }}
      >
        <Box
          sx={{
            position: 'relative',
            height: '100%',
            minHeight: 190,
            transformStyle: 'preserve-3d',
            transition: 'transform 0.45s ease',
            transform: flipped ? 'rotateY(180deg)' : 'none',
            '@media (prefers-reduced-motion: reduce)': { transition: 'none' },
          }}
        >
          <CardFace label="Question" text={card.question} hint="Cliquez pour voir la réponse" />
          <CardFace label="Réponse" text={card.answer} back />
        </Box>
      </Box>

      <Stack direction="row" sx={{ alignItems: 'center', justifyContent: 'space-between', mt: 1.5 }}>
        <IconButton onClick={() => go(index - 1)} aria-label="Fiche précédente">
          <ChevronLeft />
        </IconButton>
        <Typography variant="body2" color="text.secondary" aria-live="polite">
          Fiche {index + 1} sur {order.length}
        </Typography>
        <IconButton onClick={() => go(index + 1)} aria-label="Fiche suivante" data-testid="next-flashcard">
          <ChevronRight />
        </IconButton>
      </Stack>
    </Paper>
  );
}

function CardFace({ label, text, hint, back = false }: { label: string; text: string; hint?: string; back?: boolean }) {
  return (
    <Box
      aria-hidden
      sx={(t) => ({
        position: 'absolute',
        inset: 0,
        backfaceVisibility: 'hidden',
        transform: back ? 'rotateY(180deg)' : 'none',
        borderRadius: 2,
        p: 2.5,
        display: 'flex',
        flexDirection: 'column',
        justifyContent: 'center',
        textAlign: 'center',
        gap: 1,
        bgcolor: back ? (t.palette.mode === 'dark' ? '#1D4A3C' : '#E6F2EC') : 'action.hover',
        border: 1,
        borderColor: back ? 'primary.main' : 'divider',
      })}
    >
      <Typography variant="overline" color="text.secondary" sx={{ lineHeight: 1.5 }}>
        {label}
      </Typography>
      <Typography sx={{ fontWeight: back ? 400 : 600, fontSize: back ? '1rem' : '1.1rem', overflowWrap: 'anywhere' }}>{text}</Typography>
      {hint && (
        <Typography variant="body2" color="text.secondary">
          {hint}
        </Typography>
      )}
    </Box>
  );
}

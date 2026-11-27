import AccessTime from '@mui/icons-material/AccessTime';
import { Box, Button, Chip, Collapse, Link, Stack, TextField, Typography } from '@mui/material';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useEffect, useRef, useState } from 'react';
import { Link as RouterLink } from 'react-router-dom';
import { noteApi } from '../../api/notes';
import { formatClock, formatDateTime } from '../../lib/format';
import { ErrorState, Loading } from '../QueryState';

/** Asks the lesson's video to jump to a moment (listened to by the player in LessonPage). */
export const SEEK_EVENT = 'learnhub:seek';

const TIMESTAMP = /\[(\d{1,2}):(\d{2})(?::(\d{2}))?\]/g;

function timestamps(text: string): { label: string; seconds: number }[] {
  const found = new Map<number, string>();
  for (const m of text.matchAll(TIMESTAMP)) {
    const [a, b, c] = [Number(m[1]), Number(m[2]), m[3] === undefined ? null : Number(m[3])];
    const seconds = c === null ? a * 60 + b : a * 3600 + b * 60 + c;
    found.set(seconds, m[0].slice(1, -1));
  }
  return [...found.entries()].sort((x, y) => x[0] - y[0]).map(([seconds, label]) => ({ seconds, label }));
}

/**
 * The learner's private notes on a lesson, saved automatically. On a video lesson, "[02:15]" marks a moment:
 * a button inserts the current one, and each marked moment can be replayed.
 */
export function LessonNotes({ lessonId, courseId, slug, video }: { lessonId: number; courseId: number; slug: string; video: boolean }) {
  const queryClient = useQueryClient();
  const note = useQuery({ queryKey: ['note', lessonId], queryFn: () => noteApi.get(lessonId) });
  const [text, setText] = useState<string | null>(null);
  const [savedAt, setSavedAt] = useState<string | null>(null);
  const input = useRef<HTMLTextAreaElement>(null);
  const value = text ?? note.data?.content ?? '';
  const dirty = text !== null && text !== (note.data?.content ?? '');

  const save = useMutation({
    mutationFn: (content: string) => noteApi.save(lessonId, content),
    onSuccess: (saved) => {
      queryClient.setQueryData(['note', lessonId], saved);
      void queryClient.invalidateQueries({ queryKey: ['notes', courseId] });
      setText(null);
      setSavedAt(saved.updatedAt);
    },
  });

  // Autosave one second after the last keystroke
  const pending = useRef<string | null>(null);
  useEffect(() => {
    pending.current = dirty ? value : null;
  });
  useEffect(() => {
    if (!dirty) return;
    const timer = window.setTimeout(() => save.mutate(value), 1000);
    return () => window.clearTimeout(timer);
    // eslint-disable-next-line react-hooks/exhaustive-deps -- save is stable enough; re-run only on new text
  }, [value, dirty]);
  // Leaving the lesson saves what was not saved yet
  useEffect(
    () => () => {
      if (pending.current !== null) void noteApi.save(lessonId, pending.current);
    },
    [lessonId],
  );

  const insertMoment = () => {
    const player = document.querySelector<HTMLVideoElement>('video');
    const stamp = `[${formatClock(Math.floor(player?.currentTime ?? 0))}] `;
    const el = input.current;
    const at = el?.selectionStart ?? value.length;
    const next = value.slice(0, at) + (at > 0 && value[at - 1] !== '\n' ? '\n' : '') + stamp + value.slice(at);
    setText(next);
    requestAnimationFrame(() => el?.focus());
  };

  if (note.isLoading) return <Loading label="Chargement de vos notes" />;
  if (note.isError) return <ErrorState error={note.error} onRetry={() => note.refetch()} />;

  const moments = video ? timestamps(value) : [];
  const status = save.isPending
    ? 'Enregistrement…'
    : dirty
      ? 'Modifications non enregistrées'
      : (savedAt ?? note.data?.updatedAt)
        ? `Enregistré · ${formatDateTime(savedAt ?? note.data!.updatedAt)}`
        : 'Vos notes sont privées : vous seul les voyez.';

  return (
    <Box data-testid="lesson-notes">
      <TextField
        inputRef={input}
        label="Mes notes sur cette leçon"
        value={value}
        onChange={(e) => setText(e.target.value)}
        multiline
        minRows={6}
        fullWidth
        placeholder={video ? 'Ce que je retiens… Le bouton ci-dessous ajoute le moment de la vidéo, par exemple [02:15].' : 'Ce que je retiens, mes questions, mes exemples…'}
        slotProps={{ htmlInput: { maxLength: 10000, 'data-testid': 'note-text' } }}
      />
      <Stack direction="row" spacing={1.5} useFlexGap sx={{ mt: 1, alignItems: 'center', flexWrap: 'wrap' }}>
        {video && (
          <Button size="small" variant="outlined" startIcon={<AccessTime />} onClick={insertMoment} data-testid="note-timestamp">
            Insérer le moment de la vidéo
          </Button>
        )}
        <Typography variant="body2" color={save.isError ? 'error' : 'text.secondary'} role="status" data-testid="note-status">
          {save.isError ? 'Échec de l’enregistrement : réessayez.' : status}
        </Typography>
      </Stack>
      {moments.length > 0 && (
        <Stack direction="row" spacing={1} useFlexGap sx={{ mt: 1.5, flexWrap: 'wrap', alignItems: 'center' }}>
          <Typography variant="body2" color="text.secondary">
            Revoir :
          </Typography>
          {moments.map((m) => (
            <Chip
              key={m.seconds}
              size="small"
              icon={<AccessTime />}
              label={m.label}
              onClick={() => window.dispatchEvent(new CustomEvent(SEEK_EVENT, { detail: m.seconds }))}
              aria-label={`Revoir la vidéo à ${m.label}`}
            />
          ))}
        </Stack>
      )}
      <AllNotes courseId={courseId} slug={slug} currentLessonId={lessonId} />
    </Box>
  );
}

function AllNotes({ courseId, slug, currentLessonId }: { courseId: number; slug: string; currentLessonId: number }) {
  const [open, setOpen] = useState(false);
  const notes = useQuery({ queryKey: ['notes', courseId], queryFn: () => noteApi.forCourse(courseId), enabled: open });
  return (
    <Box sx={{ mt: 3 }}>
      <Button onClick={() => setOpen((o) => !o)} aria-expanded={open} aria-controls="all-notes" sx={{ ml: -1 }}>
        {open ? 'Masquer mes notes du cours' : 'Toutes mes notes de ce cours'}
      </Button>
      <Collapse in={open} id="all-notes">
        {notes.isLoading && <Loading />}
        {notes.data && notes.data.length === 0 && <Typography color="text.secondary">Pas encore de notes dans ce cours.</Typography>}
        <Stack component="ol" spacing={2} sx={{ listStyle: 'none', p: 0, m: 0, mt: 1 }}>
          {notes.data?.map((n) => (
            <Box component="li" key={n.lessonId} sx={{ borderLeft: 3, borderColor: n.lessonId === currentLessonId ? 'primary.main' : 'divider', pl: 2 }}>
              <Link component={RouterLink} to={`/learn/${slug}/${n.lessonId}`} sx={{ fontWeight: 600 }}>
                {n.lessonTitle}
              </Link>
              <Typography sx={{ whiteSpace: 'pre-line', overflowWrap: 'anywhere', mt: 0.5 }}>{n.content}</Typography>
            </Box>
          ))}
        </Stack>
      </Collapse>
    </Box>
  );
}

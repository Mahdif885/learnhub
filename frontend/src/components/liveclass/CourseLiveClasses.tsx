import EventOutlined from '@mui/icons-material/EventOutlined';
import { Alert, Box, Button, MenuItem, Paper, Stack, TextField, Typography } from '@mui/material';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState, type FormEvent } from 'react';
import { parseApiError } from '../../api/client';
import { liveClassApi } from '../../api/extras';
import { formatAppointment, formatDuration, plural } from '../../lib/format';
import type { LiveClass } from '../../types/extras';
import { ConfirmDialog } from '../editor/ConfirmDialog';
import { ErrorState, Loading } from '../QueryState';
import { LiveClassJoinButton } from './LiveClassJoinButton';

const DURATIONS = [30, 45, 60, 90, 120, 180];

/** "2026-12-03T18:00" in local time, the value format of a datetime-local field. */
function toLocalInput(date: Date): string {
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

function tomorrowEvening(): string {
  const date = new Date();
  date.setDate(date.getDate() + 1);
  date.setHours(18, 0, 0, 0);
  return toLocalInput(date);
}

/**
 * "Classes virtuelles" tab of the course editor: the trainer schedules a video meeting (a Jitsi Meet room),
 * every enrolled learner is notified and finds it on their home page.
 */
export function CourseLiveClasses({ courseId, enrolledCount }: { courseId: number; enrolledCount: number }) {
  const classes = useQuery({ queryKey: ['live-classes', courseId], queryFn: () => liveClassApi.list(courseId) });
  if (classes.isLoading) return <Loading label="Chargement des classes virtuelles" />;
  if (classes.isError) return <ErrorState error={classes.error} onRetry={() => classes.refetch()} />;
  if (!classes.data) return null;
  const { upcoming, past, canSchedule } = classes.data;

  return (
    <Stack spacing={3}>
      {canSchedule && <ScheduleForm courseId={courseId} enrolledCount={enrolledCount} />}

      <Box component="section" aria-labelledby="live-classes-upcoming">
        <Typography variant="h4" component="h2" id="live-classes-upcoming" sx={{ mb: 1.5 }}>
          À venir
        </Typography>
        {upcoming.length === 0 ? (
          <Typography color="text.secondary">
            Aucune classe virtuelle prévue. Programmez-en une pour répondre aux questions de vos apprenants en direct.
          </Typography>
        ) : (
          <Stack component="ul" spacing={1.5} sx={{ listStyle: 'none', m: 0, p: 0 }} data-testid="live-class-list">
            {upcoming.map((c) => (
              <LiveClassItem key={c.id} liveClass={c} canCancel={canSchedule} />
            ))}
          </Stack>
        )}
        {upcoming.length > 0 && (
          <Typography variant="body2" color="text.secondary" sx={{ mt: 1.5, maxWidth: 720 }}>
            La classe se tient dans une salle Jitsi Meet qui s'ouvre dans un nouvel onglet. Sur meet.jit.si, la première
            personne qui entre doit se connecter (compte Google ou GitHub) pour ouvrir la salle : ouvrez-la quelques minutes
            avant vos apprenants. Leur bouton « Rejoindre » s'active 15 minutes avant le début.
          </Typography>
        )}
      </Box>

      {past.length > 0 && (
        <Box component="section" aria-labelledby="live-classes-past">
          <Typography variant="h4" component="h2" id="live-classes-past" sx={{ mb: 1.5 }}>
            Passées
          </Typography>
          <Stack component="ul" spacing={1.5} sx={{ listStyle: 'none', m: 0, p: 0 }}>
            {past.map((c) => (
              <LiveClassItem key={c.id} liveClass={c} canCancel={canSchedule} />
            ))}
          </Stack>
        </Box>
      )}
    </Stack>
  );
}

function LiveClassItem({ liveClass, canCancel }: { liveClass: LiveClass; canCancel: boolean }) {
  const queryClient = useQueryClient();
  const [confirm, setConfirm] = useState(false);
  const cancel = useMutation({
    mutationFn: () => liveClassApi.cancel(liveClass.courseId, liveClass.id),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['live-classes', liveClass.courseId] }),
  });
  return (
    <Paper component="li" variant="outlined" sx={{ p: { xs: 2, sm: 2.5 }, display: 'flex', gap: 1.5 }} data-testid="live-class">
      <EventOutlined sx={{ color: liveClass.ended ? 'text.disabled' : 'primary.main', mt: 0.25 }} aria-hidden />
      <Box sx={{ flex: 1, minWidth: 0 }}>
        <Typography component="h3" sx={{ fontWeight: 600, fontSize: '1.05rem', overflowWrap: 'anywhere' }}>
          {liveClass.title}
        </Typography>
        <Typography variant="body2" color="text.secondary" sx={{ '&::first-letter': { textTransform: 'uppercase' } }}>
          {formatAppointment(liveClass.startsAt)} · {formatDuration(liveClass.durationMinutes * 60)} · {liveClass.hostName}
        </Typography>
        {liveClass.description && (
          <Typography sx={{ mt: 1, whiteSpace: 'pre-line', overflowWrap: 'anywhere' }}>{liveClass.description}</Typography>
        )}
        <Stack direction="row" spacing={1} sx={{ mt: 1.5, alignItems: 'center', flexWrap: 'wrap', rowGap: 1 }}>
          {!liveClass.ended && <LiveClassJoinButton liveClass={liveClass} host={canCancel} />}
          {canCancel && (
            <Button size="small" color="error" onClick={() => setConfirm(true)}>
              {liveClass.ended ? 'Supprimer' : 'Annuler la classe'}
            </Button>
          )}
        </Stack>
      </Box>
      <ConfirmDialog
        open={confirm}
        title={liveClass.ended ? 'Supprimer cette classe ?' : 'Annuler cette classe virtuelle ?'}
        message={
          liveClass.ended
            ? 'Elle disparaîtra de la liste des classes passées.'
            : 'Elle disparaîtra du tableau de bord de vos apprenants. Les notifications déjà envoyées ne sont pas retirées : prévenez-les avec une annonce.'
        }
        confirmLabel={liveClass.ended ? 'Supprimer' : 'Annuler la classe'}
        pending={cancel.isPending}
        onConfirm={() => cancel.mutate()}
        onClose={() => setConfirm(false)}
      />
    </Paper>
  );
}

function ScheduleForm({ courseId, enrolledCount }: { courseId: number; enrolledCount: number }) {
  const queryClient = useQueryClient();
  const [open, setOpen] = useState(false);
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [startsAt, setStartsAt] = useState(tomorrowEvening);
  const [duration, setDuration] = useState(60);
  const [error, setError] = useState<string | null>(null);
  const [done, setDone] = useState<string | null>(null);

  const schedule = useMutation({
    mutationFn: () =>
      liveClassApi.schedule(courseId, {
        title: title.trim(),
        description: description.trim() || null,
        startsAt: new Date(startsAt).toISOString(),
        durationMinutes: duration,
      }),
    onSuccess: async () => {
      setTitle('');
      setDescription('');
      setOpen(false);
      setError(null);
      setDone(`Classe programmée. ${plural(enrolledCount, 'apprenant')} ${enrolledCount > 1 ? 'ont reçu' : 'a reçu'} une notification.`);
      await queryClient.invalidateQueries({ queryKey: ['live-classes', courseId] });
    },
    onError: (e) => setError(parseApiError(e).message),
  });

  const validDate = startsAt !== '' && !Number.isNaN(new Date(startsAt).getTime());
  const submit = (e: FormEvent) => {
    e.preventDefault();
    if (title.trim() && validDate) schedule.mutate();
  };

  if (!open) {
    return (
      <Box>
        {done && (
          <Alert severity="success" role="status" sx={{ mb: 1.5 }} onClose={() => setDone(null)}>
            {done}
          </Alert>
        )}
        <Button variant="contained" startIcon={<EventOutlined />} onClick={() => setOpen(true)} data-testid="new-live-class">
          Programmer une classe
        </Button>
      </Box>
    );
  }
  return (
    <Paper variant="outlined" component="form" onSubmit={submit} sx={{ p: { xs: 2, sm: 2.5 } }} aria-label="Programmer une classe virtuelle">
      <Stack spacing={2}>
        <Typography color="text.secondary">
          Une salle de visioconférence est créée pour cette classe. Chaque apprenant inscrit reçoit une notification et
          retrouve la classe sur son tableau de bord.
        </Typography>
        <TextField
          label="Titre"
          value={title}
          onChange={(e) => setTitle(e.target.value)}
          required
          autoFocus
          placeholder="Séance de questions-réponses"
          slotProps={{ htmlInput: { maxLength: 150, 'data-testid': 'live-class-title' }, inputLabel: { shrink: true } }}
        />
        <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
          <TextField
            label="Date et heure"
            type="datetime-local"
            value={startsAt}
            onChange={(e) => setStartsAt(e.target.value)}
            required
            helperText="Heure de votre fuseau ; chaque apprenant la voit dans le sien."
            sx={{ flex: 1 }}
            slotProps={{ htmlInput: { 'data-testid': 'live-class-start' }, inputLabel: { shrink: true } }}
          />
          <TextField select label="Durée" value={duration} onChange={(e) => setDuration(Number(e.target.value))} sx={{ minWidth: 160 }}>
            {DURATIONS.map((minutes) => (
              <MenuItem key={minutes} value={minutes}>
                {formatDuration(minutes * 60)}
              </MenuItem>
            ))}
          </TextField>
        </Stack>
        <TextField
          label="Au programme (facultatif)"
          value={description}
          onChange={(e) => setDescription(e.target.value)}
          multiline
          minRows={2}
          slotProps={{ htmlInput: { maxLength: 1000 } }}
        />
        {error && <Alert severity="error">{error}</Alert>}
        <Stack direction="row" spacing={1}>
          <Button type="submit" variant="contained" disabled={!title.trim() || !validDate || schedule.isPending} data-testid="live-class-submit">
            Programmer
          </Button>
          <Button onClick={() => setOpen(false)}>Annuler</Button>
        </Stack>
      </Stack>
    </Paper>
  );
}

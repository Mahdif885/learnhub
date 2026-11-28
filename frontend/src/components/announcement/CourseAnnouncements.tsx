import CampaignOutlined from '@mui/icons-material/CampaignOutlined';
import { Alert, Box, Button, Checkbox, FormControlLabel, Paper, Stack, TextField, Typography } from '@mui/material';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState, type FormEvent } from 'react';
import { parseApiError } from '../../api/client';
import { announcementApi } from '../../api/extras';
import { formatDateTime, formatRelative, plural } from '../../lib/format';
import type { Announcement } from '../../types/extras';
import { RichText } from '../content/RichText';
import { ConfirmDialog } from '../editor/ConfirmDialog';
import { ErrorState, Loading } from '../QueryState';

/**
 * Announcements of a course: the trainer writes (every learner is notified, by e-mail if ticked);
 * enrolled learners read. Shown on the course page and in the course editor.
 */
export function CourseAnnouncements({
  courseId,
  emptyHint,
  headingLevel = 'h3',
}: {
  courseId: number;
  emptyHint?: string;
  /** Level of each announcement's title, under the page's own headings */
  headingLevel?: 'h2' | 'h3';
}) {
  const announcements = useQuery({ queryKey: ['announcements', courseId], queryFn: () => announcementApi.list(courseId) });
  if (announcements.isLoading) return <Loading label="Chargement des annonces" />;
  if (announcements.isError) return <ErrorState error={announcements.error} onRetry={() => announcements.refetch()} />;
  if (!announcements.data) return null;
  const { items, canPost } = announcements.data;
  return (
    <Stack spacing={2}>
      {canPost && <AnnouncementForm courseId={courseId} />}
      {items.length === 0 ? (
        <Typography color="text.secondary">
          {emptyHint ?? (canPost ? 'Aucune annonce publiée pour le moment.' : 'Le formateur n’a encore publié aucune annonce.')}
        </Typography>
      ) : (
        <Stack component="ul" spacing={1.5} sx={{ listStyle: 'none', m: 0, p: 0 }} data-testid="announcement-list">
          {items.map((a) => (
            <AnnouncementItem key={a.id} courseId={courseId} announcement={a} canDelete={canPost} headingLevel={headingLevel} />
          ))}
        </Stack>
      )}
    </Stack>
  );
}

function AnnouncementItem({
  courseId,
  announcement,
  canDelete,
  headingLevel,
}: {
  courseId: number;
  announcement: Announcement;
  canDelete: boolean;
  headingLevel: 'h2' | 'h3';
}) {
  const queryClient = useQueryClient();
  const [confirm, setConfirm] = useState(false);
  const remove = useMutation({
    mutationFn: () => announcementApi.remove(courseId, announcement.id),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['announcements', courseId] }),
  });
  return (
    <Paper component="li" variant="outlined" sx={{ p: { xs: 2, sm: 2.5 }, display: 'flex', gap: 1.5 }} data-testid="announcement">
      <CampaignOutlined sx={{ color: 'primary.main', mt: 0.25 }} aria-hidden />
      <Box sx={{ flex: 1, minWidth: 0 }}>
        <Typography component={headingLevel} sx={{ fontWeight: 600, fontSize: '1.05rem', overflowWrap: 'anywhere' }}>
          {announcement.title}
        </Typography>
        <Typography variant="body2" color="text.secondary" sx={{ mb: 1 }}>
          {announcement.authorName} ·{' '}
          <span title={formatDateTime(announcement.createdAt)}>{formatRelative(announcement.createdAt)}</span>
          {announcement.recipients !== null &&
            ` · envoyée à ${plural(announcement.recipients, 'apprenant')}${announcement.emailed ? ', aussi par e-mail' : ''}`}
        </Typography>
        <RichText text={announcement.body} variant="chat" />
        {canDelete && (
          <Button size="small" color="error" sx={{ mt: 1, ml: -1 }} onClick={() => setConfirm(true)}>
            Supprimer
          </Button>
        )}
      </Box>
      <ConfirmDialog
        open={confirm}
        title="Supprimer cette annonce ?"
        message="Elle disparaîtra de la page du cours. Les notifications et e-mails déjà envoyés ne sont pas retirés."
        confirmLabel="Supprimer"
        pending={remove.isPending}
        onConfirm={() => remove.mutate()}
        onClose={() => setConfirm(false)}
      />
    </Paper>
  );
}

function AnnouncementForm({ courseId }: { courseId: number }) {
  const queryClient = useQueryClient();
  const [open, setOpen] = useState(false);
  const [title, setTitle] = useState('');
  const [body, setBody] = useState('');
  const [email, setEmail] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [sent, setSent] = useState<string | null>(null);
  const post = useMutation({
    mutationFn: () => announcementApi.post(courseId, title.trim(), body.trim(), email),
    onSuccess: async (created) => {
      setTitle('');
      setBody('');
      setEmail(false);
      setOpen(false);
      setError(null);
      setSent(`Annonce publiée et envoyée à ${plural(created.recipients ?? 0, 'apprenant')}.`);
      await queryClient.invalidateQueries({ queryKey: ['announcements', courseId] });
    },
    onError: (e) => setError(parseApiError(e).message),
  });
  const submit = (e: FormEvent) => {
    e.preventDefault();
    if (title.trim() && body.trim()) post.mutate();
  };

  if (!open) {
    return (
      <Box>
        {sent && (
          <Alert severity="success" role="status" sx={{ mb: 1.5 }} onClose={() => setSent(null)}>
            {sent}
          </Alert>
        )}
        <Button variant="contained" startIcon={<CampaignOutlined />} onClick={() => setOpen(true)} data-testid="new-announcement">
          Nouvelle annonce
        </Button>
      </Box>
    );
  }
  return (
    <Paper variant="outlined" component="form" onSubmit={submit} sx={{ p: { xs: 2, sm: 2.5 } }} aria-label="Nouvelle annonce">
      <Stack spacing={2}>
        <Typography color="text.secondary">
          Chaque apprenant inscrit reçoit une notification. Idéal pour une nouvelle leçon, une session en direct ou une correction.
        </Typography>
        <TextField
          label="Titre"
          value={title}
          onChange={(e) => setTitle(e.target.value)}
          required
          autoFocus
          slotProps={{ htmlInput: { maxLength: 150, 'data-testid': 'announcement-title' } }}
        />
        <TextField
          label="Message"
          value={body}
          onChange={(e) => setBody(e.target.value)}
          required
          multiline
          minRows={4}
          helperText="Mise en forme Markdown acceptée."
          slotProps={{ htmlInput: { maxLength: 5000, 'data-testid': 'announcement-body' } }}
        />
        <FormControlLabel
          control={<Checkbox checked={email} onChange={(e) => setEmail(e.target.checked)} />}
          label="Envoyer aussi par e-mail"
        />
        {error && <Alert severity="error">{error}</Alert>}
        <Stack direction="row" spacing={1}>
          <Button type="submit" variant="contained" disabled={!title.trim() || !body.trim() || post.isPending} data-testid="announcement-submit">
            Publier
          </Button>
          <Button onClick={() => setOpen(false)}>Annuler</Button>
        </Stack>
      </Stack>
    </Paper>
  );
}

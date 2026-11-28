import ArticleOutlined from '@mui/icons-material/ArticleOutlined';
import PlayCircleOutlined from '@mui/icons-material/PlayCircleOutlined';
import TextSnippetOutlined from '@mui/icons-material/TextSnippetOutlined';
import {
  Alert,
  Box,
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  FormControlLabel,
  Stack,
  Switch,
  TextField,
  ToggleButton,
  ToggleButtonGroup,
  Typography,
  useMediaQuery,
  useTheme,
} from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { RichText } from '../content/RichText';
import { parseApiError } from '../../api/client';
import { trainerApi } from '../../api/courses';
import { formatDuration } from '../../lib/format';
import type { Lesson, LessonPayload, LessonType, MediaFile } from '../../types/course';
import { Loading } from '../QueryState';
import { FileUploadField, readVideoDuration } from './FileUploadField';

const VIDEO_TYPES = 'video/mp4,video/webm,video/ogg';
const DOCUMENT_TYPES =
  'application/pdf,application/vnd.openxmlformats-officedocument.wordprocessingml.document,application/vnd.openxmlformats-officedocument.presentationml.presentation';

/**
 * Create or edit a lesson. In edit mode the full lesson (content, file) is loaded first,
 * since the course outline only carries summaries.
 */
export function LessonDialog({
  open,
  lessonId,
  onSave,
  onClose,
}: {
  open: boolean;
  /** undefined: new lesson */
  lessonId?: number;
  onSave: (payload: LessonPayload) => Promise<unknown>;
  onClose: () => void;
}) {
  const theme = useTheme();
  const fullScreen = useMediaQuery(theme.breakpoints.down('sm'));
  const existing = useQuery({
    queryKey: ['trainer-lesson', lessonId],
    queryFn: () => trainerApi.lesson(lessonId!),
    enabled: open && lessonId !== undefined,
    staleTime: 0,
  });

  return (
    <Dialog open={open} onClose={onClose} maxWidth="md" fullWidth fullScreen={fullScreen}>
      {open && lessonId !== undefined && existing.isLoading && <Loading />}
      {open && lessonId !== undefined && existing.isError && (
        <DialogContent>
          <Alert severity="error">{parseApiError(existing.error).message}</Alert>
        </DialogContent>
      )}
      {open && (lessonId === undefined || existing.data) && (
        <LessonForm key={lessonId ?? 'new'} initial={existing.data} onSave={onSave} onClose={onClose} />
      )}
    </Dialog>
  );
}

function LessonForm({
  initial,
  onSave,
  onClose,
}: {
  initial?: Lesson;
  onSave: (payload: LessonPayload) => Promise<unknown>;
  onClose: () => void;
}) {
  const [type, setType] = useState<LessonType>(initial?.type ?? 'VIDEO');
  const [title, setTitle] = useState(initial?.title ?? '');
  const [content, setContent] = useState(initial?.content ?? '');
  const [showPreview, setShowPreview] = useState(false);
  const [media, setMedia] = useState<MediaFile | null>(initial?.media ?? null);
  const [videoSeconds, setVideoSeconds] = useState<number | null>(
    initial?.type === 'VIDEO' ? (initial.durationSeconds ?? null) : null,
  );
  const [minutes, setMinutes] = useState(
    initial && initial.type !== 'VIDEO' && initial.durationSeconds ? String(Math.round(initial.durationSeconds / 60)) : '',
  );
  const [preview, setPreview] = useState(initial?.preview ?? false);
  const [uploading, setUploading] = useState(false);
  const [submitted, setSubmitted] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  const needsFile = type !== 'TEXT';
  const fileMatchesType =
    !media || (type === 'VIDEO' ? media.contentType.startsWith('video/') : !media.contentType.startsWith('video/'));

  const errors = {
    title: !title.trim() ? 'Donnez un titre à la leçon' : undefined,
    content: type === 'TEXT' && !content.trim() ? 'Rédigez le contenu de la leçon' : undefined,
    file: needsFile && (!media || !fileMatchesType)
      ? type === 'VIDEO' ? 'Ajoutez la vidéo de la leçon' : 'Ajoutez le document de la leçon'
      : undefined,
    minutes: minutes && (!/^\d+$/.test(minutes) || Number(minutes) < 1 || Number(minutes) > 1440)
      ? 'Entre 1 et 1440 minutes'
      : undefined,
  };
  const valid = !Object.values(errors).some(Boolean);

  const submit = async () => {
    setSubmitted(true);
    if (!valid || uploading) return;
    setSaving(true);
    setError(null);
    try {
      await onSave({
        title: title.trim(),
        type,
        content: content.trim() || null,
        durationSeconds: type === 'VIDEO' ? videoSeconds : minutes ? Number(minutes) * 60 : null,
        preview,
        mediaId: needsFile ? (media?.id ?? null) : null,
      });
      onClose();
    } catch (e) {
      setError(parseApiError(e).message);
    } finally {
      setSaving(false);
    }
  };

  const show = (message: string | undefined) => (submitted ? message : undefined);

  return (
    <form
      noValidate
      onSubmit={(event) => {
        event.preventDefault();
        void submit();
      }}
    >
      <DialogTitle>{initial ? 'Modifier la leçon' : 'Nouvelle leçon'}</DialogTitle>
      <DialogContent>
        <Stack spacing={3} sx={{ pt: 1 }}>
          {error && <Alert severity="error">{error}</Alert>}

          <Box>
            <Typography id="lesson-type-label" sx={{ fontWeight: 600, mb: 1 }}>
              Type de leçon
            </Typography>
            <ToggleButtonGroup
              exclusive
              value={type}
              onChange={(_, value: LessonType | null) => value && setType(value)}
              aria-labelledby="lesson-type-label"
              sx={{ flexWrap: 'wrap' }}
            >
              <ToggleButton value="VIDEO" data-testid="lesson-type-video" sx={{ gap: 1, px: 2 }}>
                <PlayCircleOutlined /> Vidéo
              </ToggleButton>
              <ToggleButton value="DOCUMENT" data-testid="lesson-type-document" sx={{ gap: 1, px: 2 }}>
                <ArticleOutlined /> Document
              </ToggleButton>
              <ToggleButton value="TEXT" data-testid="lesson-type-text" sx={{ gap: 1, px: 2 }}>
                <TextSnippetOutlined /> Texte
              </ToggleButton>
            </ToggleButtonGroup>
          </Box>

          <TextField
            label="Titre de la leçon"
            value={title}
            onChange={(event) => setTitle(event.target.value)}
            error={Boolean(show(errors.title))}
            helperText={show(errors.title)}
            slotProps={{ htmlInput: { maxLength: 200, 'data-testid': 'lesson-title' } }}
          />

          {type === 'VIDEO' && (
            <Box>
              <FileUploadField
                label="Vidéo"
                hint="MP4, WebM ou Ogg."
                accept={VIDEO_TYPES}
                value={fileMatchesType ? media : null}
                onBusyChange={setUploading}
                onUploaded={async (uploaded, file) => {
                  setMedia(uploaded);
                  setVideoSeconds(await readVideoDuration(file));
                }}
                testId="lesson-file"
              />
              {videoSeconds !== null && media && (
                <Typography variant="body2" color="text.secondary" sx={{ mt: 1 }}>
                  Durée détectée : {formatDuration(videoSeconds)}
                </Typography>
              )}
              {show(errors.file) && <Typography color="error" variant="body2" sx={{ mt: 1 }}>{errors.file}</Typography>}
            </Box>
          )}

          {type === 'DOCUMENT' && (
            <Box>
              <FileUploadField
                label="Document"
                hint="PDF, Word (.docx) ou PowerPoint (.pptx)."
                accept={DOCUMENT_TYPES}
                value={fileMatchesType ? media : null}
                onBusyChange={setUploading}
                onUploaded={(uploaded) => setMedia(uploaded)}
                testId="lesson-file"
              />
              {show(errors.file) && <Typography color="error" variant="body2" sx={{ mt: 1 }}>{errors.file}</Typography>}
            </Box>
          )}

          <Box>
            <ToggleButtonGroup
              size="small"
              exclusive
              value={showPreview ? 'preview' : 'write'}
              onChange={(_, value: string | null) => value && setShowPreview(value === 'preview')}
              aria-label="Mode d'édition du contenu"
              sx={{ mb: 1 }}
            >
              <ToggleButton value="write">Écrire</ToggleButton>
              <ToggleButton value="preview" disabled={!content.trim()} data-testid="lesson-preview">
                Aperçu
              </ToggleButton>
            </ToggleButtonGroup>
            {showPreview ? (
              <Box sx={{ border: 1, borderColor: 'divider', borderRadius: '8px', p: 2, maxHeight: 420, overflowY: 'auto' }}>
                <RichText text={content} />
              </Box>
            ) : (
              <TextField
                label={type === 'TEXT' ? 'Contenu' : 'Notes pour les apprenants (facultatif)'}
                multiline
                minRows={type === 'TEXT' ? 8 : 3}
                value={content}
                onChange={(event) => setContent(event.target.value)}
                error={Boolean(show(errors.content))}
                helperText={
                  show(errors.content) ??
                  (type === 'VIDEO'
                    ? 'Un résumé de la vidéo ici permet aussi au tuteur IA d’en parler.'
                    : 'Mise en forme Markdown : ## Titre, **gras**, - liste, `code`, et ``` pour un bloc de code.')
                }
                slotProps={{ htmlInput: { 'data-testid': 'lesson-content' } }}
              />
            )}
          </Box>

          {type !== 'VIDEO' && (
            <TextField
              label="Temps de lecture estimé (minutes)"
              value={minutes}
              onChange={(event) => setMinutes(event.target.value.replace(/\D/g, ''))}
              error={Boolean(errors.minutes)}
              helperText={errors.minutes ?? 'Facultatif, affiché dans le programme du cours'}
              sx={{ maxWidth: 320 }}
              slotProps={{ htmlInput: { inputMode: 'numeric' } }}
            />
          )}

          <FormControlLabel
            control={<Switch checked={preview} onChange={(event) => setPreview(event.target.checked)} />}
            label="Aperçu gratuit : visible avant l'inscription"
          />
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose}>Annuler</Button>
        <Button type="submit" variant="contained" disabled={saving || uploading} data-testid="lesson-save">
          {uploading ? 'Envoi du fichier…' : initial ? 'Enregistrer' : 'Ajouter la leçon'}
        </Button>
      </DialogActions>
    </form>
  );
}

import CloudUploadOutlined from '@mui/icons-material/CloudUploadOutlined';
import { Alert, Box, Button, LinearProgress, Stack, Typography } from '@mui/material';
import axios from 'axios';
import { useEffect, useRef, useState, type DragEvent } from 'react';
import { parseApiError } from '../../api/client';
import { uploadMedia } from '../../api/courses';
import { formatFileSize } from '../../lib/format';
import type { MediaFile } from '../../types/course';

/**
 * Drop zone + file picker that uploads immediately and reports the stored file.
 * Uploading early lets the trainer keep filling the form while a large video is sent.
 */
export function FileUploadField({
  label,
  hint,
  accept,
  value,
  onUploaded,
  onBusyChange,
  testId,
}: {
  label: string;
  hint: string;
  /** e.g. "video/mp4,video/webm" */
  accept: string;
  value: MediaFile | null;
  onUploaded: (media: MediaFile, file: File) => void;
  onBusyChange?: (busy: boolean) => void;
  testId?: string;
}) {
  const inputRef = useRef<HTMLInputElement>(null);
  const abortRef = useRef<AbortController | null>(null);
  const [progress, setProgress] = useState<number | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [dragging, setDragging] = useState(false);

  // Cancel an upload still running when the dialog closes.
  useEffect(() => () => abortRef.current?.abort(), []);

  const accepted = (file: File) =>
    accept.split(',').some((type) => {
      const t = type.trim();
      return t.endsWith('/*') ? file.type.startsWith(t.slice(0, -1)) : file.type === t;
    });

  const upload = async (file: File) => {
    if (!accepted(file)) {
      setError(`Format non accepté : ${file.name}. ${hint}`);
      return;
    }
    setError(null);
    setProgress(0);
    onBusyChange?.(true);
    const controller = new AbortController();
    abortRef.current = controller;
    try {
      const media = await uploadMedia(file, setProgress, controller.signal);
      onUploaded(media, file);
    } catch (e) {
      if (!axios.isCancel(e)) setError(parseApiError(e).message);
    } finally {
      setProgress(null);
      onBusyChange?.(false);
      abortRef.current = null;
    }
  };

  const onDrop = (event: DragEvent) => {
    event.preventDefault();
    setDragging(false);
    const file = event.dataTransfer.files[0];
    if (file && progress === null) void upload(file);
  };

  return (
    <Box>
      <Typography sx={{ fontWeight: 600, mb: 1 }}>{label}</Typography>
      <Box
        onDragOver={(event) => {
          event.preventDefault();
          setDragging(true);
        }}
        onDragLeave={() => setDragging(false)}
        onDrop={onDrop}
        sx={{
          border: 2,
          borderStyle: 'dashed',
          borderColor: dragging ? 'primary.main' : 'divider',
          bgcolor: dragging ? 'action.hover' : 'transparent',
          borderRadius: 2,
          p: 2.5,
        }}
      >
        {progress !== null ? (
          <Box>
            <Stack direction="row" sx={{ justifyContent: 'space-between', mb: 1 }}>
              <Typography>Envoi en cours…</Typography>
              <Typography sx={{ fontWeight: 600 }}>{progress} %</Typography>
            </Stack>
            <LinearProgress variant="determinate" value={progress} aria-label="Progression de l'envoi" />
            <Button size="small" sx={{ mt: 1 }} onClick={() => abortRef.current?.abort()}>
              Annuler l'envoi
            </Button>
          </Box>
        ) : (
          <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2} sx={{ alignItems: { sm: 'center' } }}>
            <Box sx={{ flex: 1, minWidth: 0 }}>
              {value ? (
                <>
                  <Typography sx={{ fontWeight: 600 }} noWrap data-testid={testId ? `${testId}-name` : undefined}>
                    {value.originalName}
                  </Typography>
                  <Typography variant="body2" color="text.secondary">
                    {formatFileSize(value.size)}
                  </Typography>
                </>
              ) : (
                <Typography color="text.secondary">Glissez un fichier ici ou choisissez-le. {hint}</Typography>
              )}
            </Box>
            <Button variant="outlined" startIcon={<CloudUploadOutlined />} onClick={() => inputRef.current?.click()}>
              {value ? 'Remplacer' : 'Choisir un fichier'}
            </Button>
          </Stack>
        )}
        <input
          ref={inputRef}
          type="file"
          accept={accept}
          hidden
          data-testid={testId}
          onChange={(event) => {
            const file = event.target.files?.[0];
            event.target.value = '';
            if (file) void upload(file);
          }}
        />
      </Box>
      {error && (
        <Alert severity="error" sx={{ mt: 1 }}>
          {error}
        </Alert>
      )}
    </Box>
  );
}

/** Reads a video's length in the browser before upload, so learners see lesson durations. */
export function readVideoDuration(file: File): Promise<number | null> {
  return new Promise((resolve) => {
    const url = URL.createObjectURL(file);
    const video = document.createElement('video');
    video.preload = 'metadata';
    video.onloadedmetadata = () => {
      URL.revokeObjectURL(url);
      resolve(Number.isFinite(video.duration) ? Math.round(video.duration) : null);
    };
    video.onerror = () => {
      URL.revokeObjectURL(url);
      resolve(null);
    };
    video.src = url;
  });
}

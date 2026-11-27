import { zodResolver } from '@hookform/resolvers/zod';
import { Alert, Box, Button, MenuItem, Stack, TextField } from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { Controller, useForm } from 'react-hook-form';
import { z } from 'zod';
import { parseApiError } from '../../api/client';
import { catalogApi } from '../../api/courses';
import { LANGUAGE_LABELS, LEVEL_LABELS } from '../../lib/format';
import type { CourseDetail, CourseLevel, CoursePayload, MediaFile } from '../../types/course';
import { CourseCover } from '../course/CourseCover';
import { FileUploadField } from './FileUploadField';

const schema = z.object({
  title: z.string().trim().min(1, 'Donnez un titre au cours').max(200),
  shortDescription: z.string().max(500, '500 caractères maximum'),
  description: z.string().max(20000),
  level: z.enum(['BEGINNER', 'INTERMEDIATE', 'ADVANCED']),
  language: z.string().regex(/^[a-z]{2}$/),
  categoryId: z.string(),
  estimatedDurationMinutes: z
    .string()
    .refine((v) => v === '' || (/^\d+$/.test(v) && Number(v) >= 1 && Number(v) <= 10000), 'Entre 1 et 10 000 minutes'),
});
type FormValues = z.infer<typeof schema>;

function toValues(course: CourseDetail): FormValues {
  const s = course.summary;
  return {
    title: s.title,
    shortDescription: s.shortDescription ?? '',
    description: course.description ?? '',
    level: s.level,
    language: s.language,
    categoryId: s.category ? String(s.category.id) : '',
    estimatedDurationMinutes: s.estimatedDurationMinutes ? String(s.estimatedDurationMinutes) : '',
  };
}

/** General information of a course: what learners read in the catalog and on the course page. */
export function CourseInfoForm({
  course,
  onSave,
}: {
  course: CourseDetail;
  onSave: (payload: CoursePayload) => Promise<unknown>;
}) {
  const categories = useQuery({ queryKey: ['categories'], queryFn: catalogApi.categories, staleTime: 5 * 60_000 });
  const [thumbnail, setThumbnail] = useState<{ id: number | null; url: string | null }>({
    id: course.thumbnailId,
    url: course.summary.thumbnailUrl,
  });
  const [uploading, setUploading] = useState(false);
  const [message, setMessage] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  const {
    register,
    control,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting, isDirty },
  } = useForm<FormValues>({ resolver: zodResolver(schema), defaultValues: toValues(course) });

  const thumbnailChanged = thumbnail.id !== course.thumbnailId;

  const onSubmit = async (values: FormValues) => {
    setMessage(null);
    try {
      await onSave({
        title: values.title.trim(),
        shortDescription: values.shortDescription.trim() || null,
        description: values.description.trim() || null,
        level: values.level as CourseLevel,
        language: values.language,
        categoryId: values.categoryId ? Number(values.categoryId) : null,
        estimatedDurationMinutes: values.estimatedDurationMinutes ? Number(values.estimatedDurationMinutes) : null,
        thumbnailId: thumbnail.id,
      });
      reset(values);
      setMessage({ type: 'success', text: 'Modifications enregistrées.' });
    } catch (e) {
      setMessage({ type: 'error', text: parseApiError(e).message });
    }
  };

  return (
    <Box component="form" noValidate onSubmit={handleSubmit(onSubmit)}>
      <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '3fr 2fr' }, gap: 4 }}>
        <Stack spacing={2.5}>
          <TextField
            label="Titre"
            {...register('title')}
            error={Boolean(errors.title)}
            helperText={errors.title?.message}
            slotProps={{ htmlInput: { 'data-testid': 'course-title-input' } }}
          />
          <TextField
            label="Résumé"
            multiline
            minRows={2}
            {...register('shortDescription')}
            error={Boolean(errors.shortDescription)}
            helperText={errors.shortDescription?.message ?? 'Une ou deux phrases, affichées dans le catalogue'}
          />
          <TextField
            label="Description détaillée"
            multiline
            minRows={6}
            {...register('description')}
            helperText="Objectifs, prérequis, public visé. Affichée sur la page du cours."
          />
          <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr' }, gap: 2 }}>
            <Controller
              name="level"
              control={control}
              render={({ field }) => (
                <TextField select label="Niveau" {...field}>
                  {(Object.keys(LEVEL_LABELS) as CourseLevel[]).map((level) => (
                    <MenuItem key={level} value={level}>
                      {LEVEL_LABELS[level]}
                    </MenuItem>
                  ))}
                </TextField>
              )}
            />
            <Controller
              name="categoryId"
              control={control}
              render={({ field }) => (
                <TextField select label="Catégorie" {...field}>
                  <MenuItem value="">Sans catégorie</MenuItem>
                  {categories.data?.map((c) => (
                    <MenuItem key={c.id} value={String(c.id)}>
                      {c.name}
                    </MenuItem>
                  ))}
                </TextField>
              )}
            />
            <Controller
              name="language"
              control={control}
              render={({ field }) => (
                <TextField select label="Langue" {...field}>
                  {Object.entries(LANGUAGE_LABELS).map(([code, label]) => (
                    <MenuItem key={code} value={code}>
                      {label}
                    </MenuItem>
                  ))}
                </TextField>
              )}
            />
            <TextField
              label="Durée estimée (minutes)"
              {...register('estimatedDurationMinutes')}
              error={Boolean(errors.estimatedDurationMinutes)}
              helperText={errors.estimatedDurationMinutes?.message ?? 'Si les leçons n’ont pas de durée'}
              slotProps={{ htmlInput: { inputMode: 'numeric' } }}
            />
          </Box>
        </Stack>

        <Stack spacing={2}>
          <CourseCover id={course.summary.id} title={course.summary.title} thumbnailUrl={thumbnail.url} category={course.summary.category?.slug} height={180} radius={12} />
          <FileUploadField
            label="Image de couverture"
            hint="PNG, JPEG ou WebP, idéalement 1200 × 675."
            accept="image/png,image/jpeg,image/webp"
            value={null}
            onBusyChange={setUploading}
            onUploaded={(media: MediaFile) => setThumbnail({ id: media.id, url: media.contentUrl })}
          />
          {thumbnail.id && (
            <Button sx={{ alignSelf: 'flex-start' }} onClick={() => setThumbnail({ id: null, url: null })}>
              Retirer l'image
            </Button>
          )}
        </Stack>
      </Box>

      <Stack direction="row" spacing={2} sx={{ mt: 3, alignItems: 'center', flexWrap: 'wrap' }}>
        <Button
          type="submit"
          variant="contained"
          disabled={isSubmitting || uploading || (!isDirty && !thumbnailChanged)}
          data-testid="course-save"
        >
          {isSubmitting ? 'Enregistrement…' : 'Enregistrer les modifications'}
        </Button>
        {message && (
          <Alert severity={message.type} sx={{ py: 0 }} onClose={() => setMessage(null)}>
            {message.text}
          </Alert>
        )}
      </Stack>
    </Box>
  );
}

import Add from '@mui/icons-material/Add';
import AutoAwesome from '@mui/icons-material/AutoAwesome';
import {
  Alert,
  Box,
  Button,
  ButtonBase,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  MenuItem,
  Paper,
  Stack,
  TextField,
  Typography,
} from '@mui/material';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { Link as RouterLink, useNavigate, useSearchParams } from 'react-router-dom';
import { parseApiError } from '../api/client';
import { trainerApi } from '../api/courses';
import { useAuth } from '../auth/AuthContext';
import { StatusChip } from '../components/course/CourseChips';
import { CourseCover } from '../components/course/CourseCover';
import { ErrorState, Loading } from '../components/QueryState';
import { formatDate, LEVEL_LABELS, plural } from '../lib/format';
import type { CourseLevel } from '../types/course';

/** The trainer's courses (all courses for admins) and the entry point to create one. */
export function StudioPage() {
  const { user } = useAuth();
  // /studio?new=1 (the "Nouveau cours" shortcut of the home page) opens the dialog at once
  const [params] = useSearchParams();
  const [creating, setCreating] = useState(() => params.get('new') === '1');
  const courses = useQuery({ queryKey: ['trainer-courses'], queryFn: trainerApi.myCourses });

  return (
    <Box sx={{ maxWidth: 1100 }}>
      <Stack
        direction={{ xs: 'column', sm: 'row' }}
        spacing={2}
        sx={{ mb: 4, justifyContent: 'space-between', alignItems: { sm: 'flex-end' } }}
      >
        <Box>
          <Typography variant="h2" component="h1" sx={{ mb: 1 }}>
            Mes formations
          </Typography>
          <Typography color="text.secondary">
            {user?.role === 'ADMIN'
              ? 'Tous les cours de la plateforme, publiés ou en brouillon.'
              : 'Vos cours, publiés ou en brouillon. Un brouillon n’est visible que par vous.'}
          </Typography>
        </Box>
        <Stack direction="row" spacing={1.5} sx={{ flexShrink: 0, flexWrap: 'wrap', rowGap: 1 }}>
          <Button startIcon={<AutoAwesome />} component={RouterLink} to="/studio/new-with-ai" data-testid="new-course-ai">
            Créer avec l'IA
          </Button>
          <Button variant="contained" startIcon={<Add />} onClick={() => setCreating(true)} data-testid="new-course">
            Nouveau cours
          </Button>
        </Stack>
      </Stack>

      {courses.isLoading && <Loading />}
      {courses.isError && <ErrorState error={courses.error} onRetry={() => courses.refetch()} />}

      {courses.data?.length === 0 && (
        <Paper variant="outlined" sx={{ p: 4 }}>
          <Typography variant="h4" component="p" sx={{ mb: 1 }}>
            Créez votre premier cours
          </Typography>
          <Typography color="text.secondary" sx={{ mb: 3, maxWidth: 560 }}>
            Commencez par un titre : vous pourrez ensuite construire le programme, ajouter vos vidéos et documents, puis
            publier le cours quand il est prêt.
          </Typography>
          <Stack direction="row" spacing={1.5} sx={{ flexWrap: 'wrap', rowGap: 1 }}>
            <Button variant="contained" startIcon={<Add />} onClick={() => setCreating(true)}>
              Nouveau cours
            </Button>
            <Button startIcon={<AutoAwesome />} component={RouterLink} to="/studio/new-with-ai">
              Créer avec l'IA
            </Button>
          </Stack>
        </Paper>
      )}

      <Stack component="ul" spacing={1.5} sx={{ listStyle: 'none', m: 0, p: 0 }}>
        {courses.data?.map((course) => (
          <Paper component="li" variant="outlined" key={course.id} sx={{ overflow: 'hidden' }}>
            <ButtonBase
              component={RouterLink}
              to={`/studio/courses/${course.id}`}
              data-testid="studio-course"
              sx={{
                width: '100%',
                display: 'grid',
                gridTemplateColumns: { xs: '96px 1fr', sm: '140px 1fr auto' },
                alignItems: 'stretch',
                textAlign: 'left',
                '&:hover': { bgcolor: 'action.hover' },
              }}
            >
              <CourseCover id={course.id} title={course.title} thumbnailUrl={course.thumbnailUrl} category={course.category?.slug} height="100%" />
              <Box sx={{ p: 2, minWidth: 0 }}>
                <Typography variant="h5" component="h2" noWrap>
                  {course.title}
                </Typography>
                <Typography variant="body2" color="text.secondary">
                  {plural(course.moduleCount, 'module')}, {plural(course.lessonCount, 'leçon')},{' '}
                  {plural(course.enrollmentCount, 'inscrit')}
                </Typography>
                <Typography variant="body2" color="text.secondary">
                  Modifié le {formatDate(course.updatedAt)}
                  {user?.role === 'ADMIN' && `, par ${course.trainer.firstName} ${course.trainer.lastName}`}
                </Typography>
              </Box>
              <Box sx={{ p: 2, display: { xs: 'none', sm: 'flex' }, alignItems: 'center' }}>
                <StatusChip status={course.status} />
              </Box>
            </ButtonBase>
          </Paper>
        ))}
      </Stack>

      <NewCourseDialog open={creating} onClose={() => setCreating(false)} />
    </Box>
  );
}

function NewCourseDialog({ open, onClose }: { open: boolean; onClose: () => void }) {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [title, setTitle] = useState('');
  const [level, setLevel] = useState<CourseLevel>('BEGINNER');
  const [touched, setTouched] = useState(false);

  const create = useMutation({
    mutationFn: () =>
      trainerApi.create({
        title: title.trim(),
        level,
        shortDescription: null,
        description: null,
        language: 'fr',
        categoryId: null,
        estimatedDurationMinutes: null,
        thumbnailId: null,
      }),
    onSuccess: (course) => {
      void queryClient.invalidateQueries({ queryKey: ['trainer-courses'] });
      navigate(`/studio/courses/${course.summary.id}`);
    },
  });

  const titleError = touched && !title.trim() ? 'Donnez un titre au cours' : undefined;

  return (
    <Dialog open={open} onClose={onClose} maxWidth="sm" fullWidth>
      <form
        noValidate
        onSubmit={(event) => {
          event.preventDefault();
          setTouched(true);
          if (title.trim()) create.mutate();
        }}
      >
        <DialogTitle>Nouveau cours</DialogTitle>
        <DialogContent>
          <Stack spacing={2.5} sx={{ pt: 1 }}>
            {create.isError && <Alert severity="error">{parseApiError(create.error).message}</Alert>}
            <TextField
              label="Titre du cours"
              autoFocus
              value={title}
              onChange={(event) => setTitle(event.target.value)}
              error={Boolean(titleError)}
              helperText={titleError ?? 'Vous pourrez le modifier plus tard'}
              slotProps={{ htmlInput: { maxLength: 200, 'data-testid': 'new-course-title' } }}
            />
            <TextField select label="Niveau" value={level} onChange={(event) => setLevel(event.target.value as CourseLevel)}>
              {(Object.keys(LEVEL_LABELS) as CourseLevel[]).map((value) => (
                <MenuItem key={value} value={value}>
                  {LEVEL_LABELS[value]}
                </MenuItem>
              ))}
            </TextField>
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={onClose}>Annuler</Button>
          <Button type="submit" variant="contained" disabled={create.isPending} data-testid="new-course-create">
            Créer le cours
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  );
}

import ArrowBack from '@mui/icons-material/ArrowBack';
import VisibilityOutlined from '@mui/icons-material/VisibilityOutlined';
import { Alert, Box, Button, Link, Stack, Tab, Tabs, Typography } from '@mui/material';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { Link as RouterLink, useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { parseApiError } from '../api/client';
import { trainerApi } from '../api/courses';
import { StatusChip } from '../components/course/CourseChips';
import { ConfirmDialog } from '../components/editor/ConfirmDialog';
import { CourseInfoForm } from '../components/editor/CourseInfoForm';
import { CourseLearnersTab } from '../components/editor/CourseLearnersTab';
import { CourseFunnelTab } from '../components/editor/CourseFunnelTab';
import { CourseAnnouncements } from '../components/announcement/CourseAnnouncements';
import { CourseLiveClasses } from '../components/liveclass/CourseLiveClasses';
import { PublishChecklist } from '../components/editor/PublishChecklist';
import { CurriculumEditor } from '../components/editor/CurriculumEditor';
import { ErrorState, Loading } from '../components/QueryState';
import { plural } from '../lib/format';
import type { CourseDetail } from '../types/course';

type TabKey = 'program' | 'learners' | 'stats' | 'classes' | 'announcements' | 'info';
const TABS: TabKey[] = ['program', 'learners', 'stats', 'classes', 'announcements', 'info'];

/** Trainer workspace for one course: program (modules and lessons), general information, publication. */
export function CourseEditorPage() {
  const id = Number(useParams().id);
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [params, setParams] = useSearchParams();
  const requested = params.get('tab');
  const tab: TabKey = TABS.find((key) => key === requested) ?? 'program';
  const [error, setError] = useState<string | null>(null);
  const [confirmDelete, setConfirmDelete] = useState(false);

  const queryKey = ['trainer-course', id];
  const course = useQuery({ queryKey, queryFn: () => trainerApi.course(id), enabled: Number.isFinite(id) });

  // "Prêt à publier ?": asked again whenever the course changes (its key starts with the course's key)
  const readinessKey = [...queryKey, 'readiness'];
  const draft = course.data?.summary.status === 'DRAFT';
  const readiness = useQuery({
    queryKey: readinessKey,
    queryFn: () => trainerApi.readiness(id),
    enabled: Number.isFinite(id) && draft,
    staleTime: 0,
  });

  const store = (data: CourseDetail) => {
    queryClient.setQueryData(queryKey, data);
    void queryClient.invalidateQueries({ queryKey: readinessKey });
    void queryClient.invalidateQueries({ queryKey: ['trainer-courses'] });
    void queryClient.invalidateQueries({ queryKey: ['course', data.summary.slug] });
  };

  const publication = useMutation({
    mutationFn: (publish: boolean) => (publish ? trainerApi.publish(id) : trainerApi.unpublish(id)),
    onSuccess: (data) => {
      setError(null);
      store(data);
      void queryClient.invalidateQueries({ queryKey: ['catalog'] });
    },
    onError: (e) => setError(parseApiError(e).message),
  });

  const removal = useMutation({
    mutationFn: () => trainerApi.remove(id),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['trainer-courses'] });
      navigate('/studio', { replace: true });
    },
    onError: (e) => {
      setConfirmDelete(false);
      setError(parseApiError(e).message);
    },
  });

  if (course.isLoading) return <Loading />;
  if (course.isError) return <ErrorState error={course.error} onRetry={() => course.refetch()} />;
  if (!course.data) return null;

  const detail = course.data;
  const { summary } = detail;
  const published = summary.status === 'PUBLISHED';

  return (
    <Box sx={{ maxWidth: 1100 }}>
      <Link component={RouterLink} to="/studio" sx={{ display: 'inline-flex', alignItems: 'center', gap: 0.5, mb: 2 }}>
        <ArrowBack fontSize="small" /> Mes formations
      </Link>

      <Stack
        direction={{ xs: 'column', md: 'row' }}
        spacing={2}
        sx={{ mb: 3, justifyContent: 'space-between', alignItems: { md: 'flex-end' } }}
      >
        <Box sx={{ minWidth: 0 }}>
          <Stack direction="row" spacing={1.5} sx={{ alignItems: 'center', mb: 1 }}>
            <StatusChip status={summary.status} />
            <Typography variant="body2" color="text.secondary">
              {plural(summary.moduleCount, 'module')}, {plural(summary.lessonCount, 'leçon')},{' '}
              {plural(summary.enrollmentCount, 'inscrit')}
            </Typography>
          </Stack>
          <Typography variant="h2" component="h1" data-testid="editor-title">
            {summary.title}
          </Typography>
        </Box>
        <Stack direction="row" spacing={1.5} sx={{ flexShrink: 0, flexWrap: 'wrap', rowGap: 1 }}>
          <Button startIcon={<VisibilityOutlined />} component={RouterLink} to={`/catalog/${summary.slug}`}>
            Voir la page
          </Button>
          {published ? (
            <Button variant="outlined" disabled={publication.isPending} onClick={() => publication.mutate(false)} data-testid="unpublish">
              Repasser en brouillon
            </Button>
          ) : (
            <Button
              variant="contained"
              disabled={publication.isPending || readiness.data?.canPublish === false}
              onClick={() => publication.mutate(true)}
              data-testid="publish"
            >
              Publier le cours
            </Button>
          )}
        </Stack>
      </Stack>

      {error && (
        <Alert severity="error" onClose={() => setError(null)} sx={{ mb: 2 }}>
          {error}
        </Alert>
      )}
      {!published && readiness.data && (
        <PublishChecklist
          readiness={readiness.data}
          onOpenTab={(target) => setParams(target === 'program' ? {} : { tab: target }, { replace: true })}
        />
      )}

      <Tabs
        value={tab}
        onChange={(_, value: TabKey) => setParams(value === 'program' ? {} : { tab: value }, { replace: true })}
        variant="scrollable"
        allowScrollButtonsMobile
        sx={{ borderBottom: 1, borderColor: 'divider', mb: 3 }}
      >
        <Tab value="program" label="Programme" data-testid="tab-program" />
        <Tab value="learners" label={`Apprenants (${summary.enrollmentCount})`} data-testid="tab-learners" />
        <Tab value="stats" label="Statistiques" data-testid="tab-stats" />
        <Tab value="classes" label="Classes virtuelles" data-testid="tab-classes" />
        <Tab value="announcements" label="Annonces" data-testid="tab-announcements" />
        <Tab value="info" label="Informations" data-testid="tab-info" />
      </Tabs>

      {tab === 'program' && <CurriculumEditor course={detail} />}
      {tab === 'learners' && <CourseLearnersTab courseId={summary.id} />}
      {tab === 'stats' && <CourseFunnelTab courseId={summary.id} />}
      {tab === 'classes' && <CourseLiveClasses courseId={summary.id} enrolledCount={summary.enrollmentCount} />}
      {tab === 'announcements' && (
        <CourseAnnouncements
          courseId={summary.id}
          headingLevel="h2"
          emptyHint="Aucune annonce pour le moment. Prévenez vos apprenants d'une nouvelle leçon, d'une session en direct ou d'une correction."
        />
      )}
      {tab === 'info' && (
        <>
          <CourseInfoForm key={detail.summary.updatedAt} course={detail} onSave={(payload) => trainerApi.update(id, payload).then(store)} />
          <Box sx={{ mt: 6, pt: 3, borderTop: 1, borderColor: 'divider' }}>
            <Typography variant="h5" component="h2" sx={{ mb: 1 }}>
              Supprimer le cours
            </Typography>
            <Typography color="text.secondary" sx={{ mb: 2, maxWidth: 640 }}>
              {summary.enrollmentCount > 0
                ? 'Des apprenants sont inscrits à ce cours : repassez-le en brouillon pour le retirer du catalogue.'
                : 'Le cours, ses modules, ses leçons et ses quiz seront définitivement supprimés.'}
            </Typography>
            <Button color="error" variant="outlined" disabled={summary.enrollmentCount > 0} onClick={() => setConfirmDelete(true)}>
              Supprimer le cours
            </Button>
          </Box>
        </>
      )}

      <ConfirmDialog
        open={confirmDelete}
        title="Supprimer ce cours ?"
        message={`« ${summary.title} » et tout son contenu seront définitivement supprimés.`}
        confirmLabel="Supprimer le cours"
        pending={removal.isPending}
        onConfirm={() => removal.mutate()}
        onClose={() => setConfirmDelete(false)}
      />
    </Box>
  );
}

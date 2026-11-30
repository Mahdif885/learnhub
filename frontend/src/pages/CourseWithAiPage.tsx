import ArrowBack from '@mui/icons-material/ArrowBack';
import AutoAwesome from '@mui/icons-material/AutoAwesome';
import DeleteOutlined from '@mui/icons-material/DeleteOutlined';
import { Alert, Box, Button, FormLabel, IconButton, LinearProgress, Link, MenuItem, Paper, Slider, Stack, TextField, Tooltip, Typography } from '@mui/material';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useEffect, useState, type FormEvent } from 'react';
import { Link as RouterLink, useNavigate } from 'react-router-dom';
import { parseApiError } from '../api/client';
import { trainerApi } from '../api/courses';
import { LEVEL_LABELS, plural } from '../lib/format';
import type { CourseLevel, CourseOutline } from '../types/course';

/**
 * "Créer un cours avec l'IA": the trainer describes the course, the model proposes a plan (title, objectives,
 * modules and lessons), the trainer corrects it, then a draft course is created with one text lesson per planned
 * lesson. Nothing is saved before the last step, and the draft is never published by itself.
 */
export function CourseWithAiPage() {
  const [outline, setOutline] = useState<CourseOutline | null>(null);
  return (
    <Box sx={{ maxWidth: 900 }}>
      <Link component={RouterLink} to="/studio" sx={{ display: 'inline-flex', alignItems: 'center', gap: 0.5, mb: 2 }}>
        <ArrowBack fontSize="small" /> Mes formations
      </Link>
      <Stack direction="row" spacing={1.25} sx={{ alignItems: 'center', mb: 1 }}>
        <AutoAwesome color="primary" aria-hidden />
        <Typography variant="h2" component="h1" data-testid="ai-course-title">
          Créer un cours avec l'IA
        </Typography>
      </Stack>
      <Typography color="text.secondary" sx={{ mb: 3, maxWidth: 720 }}>
        {outline
          ? 'Relisez le plan proposé et corrigez-le : titres, modules, leçons. Le brouillon est créé seulement quand vous le demandez.'
          : 'Décrivez le cours : l’IA propose un plan, que vous corrigez avant de créer le brouillon. Le contenu des leçons reste à rédiger par vous.'}
      </Typography>
      {outline ? (
        <OutlineReview outline={outline} onChange={setOutline} onRestart={() => setOutline(null)} />
      ) : (
        <OutlineForm onOutline={setOutline} />
      )}
    </Box>
  );
}

function OutlineForm({ onOutline }: { onOutline: (outline: CourseOutline) => void }) {
  const [topic, setTopic] = useState('');
  const [audience, setAudience] = useState('');
  const [level, setLevel] = useState<CourseLevel>('BEGINNER');
  const [modules, setModules] = useState(4);
  const [elapsed, setElapsed] = useState(0);

  const generate = useMutation({
    mutationFn: () => trainerApi.outline({ topic: topic.trim(), audience: audience.trim() || null, level, modules }),
    onSuccess: onOutline,
  });

  // Elapsed time while waiting: a local model on a CPU can take a minute or two
  useEffect(() => {
    if (!generate.isPending) return;
    const started = Date.now();
    const timer = window.setInterval(() => setElapsed(Math.round((Date.now() - started) / 1000)), 1000);
    return () => window.clearInterval(timer);
  }, [generate.isPending]);

  const submit = (event: FormEvent) => {
    event.preventDefault();
    if (topic.trim() && !generate.isPending) {
      setElapsed(0);
      generate.mutate();
    }
  };

  return (
    <Paper variant="outlined" component="form" onSubmit={submit} sx={{ p: { xs: 2, sm: 3 } }} aria-label="Décrire le cours">
      <Stack spacing={3}>
        <TextField
          label="Sujet du cours"
          value={topic}
          onChange={(e) => setTopic(e.target.value)}
          required
          autoFocus
          disabled={generate.isPending}
          placeholder="Les bases de SQL pour analyser des ventes"
          helperText="Une phrase suffit. Plus elle est précise, meilleur est le plan."
          slotProps={{ htmlInput: { maxLength: 200, 'data-testid': 'ai-course-topic' }, inputLabel: { shrink: true } }}
        />
        <TextField
          label="Public visé (facultatif)"
          value={audience}
          onChange={(e) => setAudience(e.target.value)}
          disabled={generate.isPending}
          placeholder="Étudiants en gestion, à l'aise avec un tableur"
          slotProps={{ htmlInput: { maxLength: 300 }, inputLabel: { shrink: true } }}
        />
        <Stack direction={{ xs: 'column', sm: 'row' }} spacing={3} sx={{ alignItems: { sm: 'flex-start' } }}>
          <TextField
            select
            label="Niveau"
            value={level}
            onChange={(e) => setLevel(e.target.value as CourseLevel)}
            disabled={generate.isPending}
            sx={{ minWidth: 200 }}
          >
            {(Object.keys(LEVEL_LABELS) as CourseLevel[]).map((value) => (
              <MenuItem key={value} value={value}>
                {LEVEL_LABELS[value]}
              </MenuItem>
            ))}
          </TextField>
          <Box sx={{ flex: 1, maxWidth: 360 }}>
            <FormLabel id="ai-course-modules">Nombre de modules : {modules}</FormLabel>
            <Slider
              aria-labelledby="ai-course-modules"
              value={modules}
              onChange={(_, value) => setModules(value as number)}
              min={2}
              max={6}
              step={1}
              marks
              disabled={generate.isPending}
            />
          </Box>
        </Stack>

        {generate.isError && <Alert severity="error">{parseApiError(generate.error).message}</Alert>}
        {generate.isPending && (
          <Box role="status">
            <LinearProgress aria-label="Génération du plan en cours" sx={{ mb: 1 }} />
            <Typography color="text.secondary">
              Le modèle rédige le plan… {elapsed} s. Avec le modèle local, comptez une à deux minutes.
            </Typography>
          </Box>
        )}
        <Box>
          <Button type="submit" variant="contained" startIcon={<AutoAwesome />} disabled={!topic.trim() || generate.isPending} data-testid="ai-course-generate">
            Proposer un plan
          </Button>
        </Box>
      </Stack>
    </Paper>
  );
}

function OutlineReview({
  outline,
  onChange,
  onRestart,
}: {
  outline: CourseOutline;
  onChange: (outline: CourseOutline) => void;
  onRestart: () => void;
}) {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const lessonCount = outline.modules.reduce((sum, m) => sum + m.lessons.length, 0);
  const complete =
    outline.title.trim() !== '' &&
    outline.modules.length > 0 &&
    outline.modules.every((m) => m.title.trim() !== '' && m.lessons.length > 0 && m.lessons.every((l) => l.title.trim() !== ''));

  const create = useMutation({
    mutationFn: () => trainerApi.createFromOutline(outline),
    onSuccess: (course) => {
      void queryClient.invalidateQueries({ queryKey: ['trainer-courses'] });
      void queryClient.invalidateQueries({ queryKey: ['trainer-dashboard'] });
      navigate(`/studio/courses/${course.summary.id}`);
    },
  });

  const setModule = (index: number, title: string) =>
    onChange({ ...outline, modules: outline.modules.map((m, i) => (i === index ? { ...m, title } : m)) });
  const removeModule = (index: number) => onChange({ ...outline, modules: outline.modules.filter((_, i) => i !== index) });
  const setLesson = (moduleIndex: number, lessonIndex: number, title: string) =>
    onChange({
      ...outline,
      modules: outline.modules.map((m, i) =>
        i === moduleIndex ? { ...m, lessons: m.lessons.map((l, j) => (j === lessonIndex ? { ...l, title } : l)) } : m,
      ),
    });
  const removeLesson = (moduleIndex: number, lessonIndex: number) =>
    onChange({
      ...outline,
      modules: outline.modules.map((m, i) => (i === moduleIndex ? { ...m, lessons: m.lessons.filter((_, j) => j !== lessonIndex) } : m)),
    });

  return (
    <Stack spacing={3} data-testid="ai-course-outline">
      <Paper variant="outlined" sx={{ p: { xs: 2, sm: 3 } }}>
        <Stack spacing={2.5}>
          <TextField
            label="Titre du cours"
            value={outline.title}
            onChange={(e) => onChange({ ...outline, title: e.target.value })}
            required
            error={!outline.title.trim()}
            slotProps={{ htmlInput: { maxLength: 200, 'data-testid': 'ai-course-outline-title' } }}
          />
          <TextField
            label="Phrase d'accroche"
            value={outline.shortDescription ?? ''}
            onChange={(e) => onChange({ ...outline, shortDescription: e.target.value || null })}
            slotProps={{ htmlInput: { maxLength: 500 } }}
          />
          <TextField
            label="Description"
            value={outline.description ?? ''}
            onChange={(e) => onChange({ ...outline, description: e.target.value || null })}
            multiline
            minRows={3}
            slotProps={{ htmlInput: { maxLength: 5000 } }}
          />
          {outline.objectives.length > 0 && (
            <Box>
              <Typography variant="h6" component="h2" sx={{ mb: 0.5 }}>
                Objectifs
              </Typography>
              <Box component="ul" sx={{ m: 0, pl: 2.5 }}>
                {outline.objectives.map((objective) => (
                  <li key={objective}>{objective}</li>
                ))}
              </Box>
            </Box>
          )}
          {outline.skills.length > 0 && (
            <Typography color="text.secondary">Compétences : {outline.skills.join(', ')}</Typography>
          )}
          <Typography variant="body2" color="text.secondary">
            Les objectifs, les compétences, la catégorie et l'image se modifient ensuite dans l'onglet Informations du cours.
          </Typography>
        </Stack>
      </Paper>

      <Box component="section" aria-labelledby="ai-course-program">
        <Typography variant="h4" component="h2" id="ai-course-program" sx={{ mb: 0.5 }}>
          Programme proposé
        </Typography>
        <Typography color="text.secondary" sx={{ mb: 2 }}>
          {plural(outline.modules.length, 'module')}, {plural(lessonCount, 'leçon')}. Chaque leçon devient une leçon texte à rédiger ; son
          résumé en est le point de départ.
        </Typography>
        <Stack component="ol" spacing={2} sx={{ listStyle: 'none', m: 0, p: 0 }}>
          {outline.modules.map((module, moduleIndex) => (
            // Index keys: items are edited in place, and removed without being reordered
            <Paper component="li" variant="outlined" key={moduleIndex} sx={{ p: { xs: 2, sm: 2.5 } }}>
              <Stack direction="row" spacing={1} sx={{ alignItems: 'flex-start', mb: 1.5 }}>
                <TextField
                  label={`Module ${moduleIndex + 1}`}
                  value={module.title}
                  onChange={(e) => setModule(moduleIndex, e.target.value)}
                  required
                  error={!module.title.trim()}
                  fullWidth
                  size="small"
                  slotProps={{ htmlInput: { maxLength: 200 } }}
                />
                <Tooltip title="Retirer ce module">
                  <span>
                    <IconButton
                      aria-label={`Retirer le module ${moduleIndex + 1}`}
                      onClick={() => removeModule(moduleIndex)}
                      disabled={outline.modules.length === 1}
                    >
                      <DeleteOutlined />
                    </IconButton>
                  </span>
                </Tooltip>
              </Stack>
              <Stack component="ol" spacing={1.5} sx={{ listStyle: 'none', m: 0, p: 0, pl: { sm: 2 } }}>
                {module.lessons.map((lesson, lessonIndex) => (
                  <Box component="li" key={lessonIndex}>
                    <Stack direction="row" spacing={1} sx={{ alignItems: 'flex-start' }}>
                      <TextField
                        label={`Leçon ${moduleIndex + 1}.${lessonIndex + 1}`}
                        value={lesson.title}
                        onChange={(e) => setLesson(moduleIndex, lessonIndex, e.target.value)}
                        required
                        error={!lesson.title.trim()}
                        helperText={lesson.summary ?? undefined}
                        fullWidth
                        size="small"
                        slotProps={{ htmlInput: { maxLength: 200 } }}
                      />
                      <Tooltip title="Retirer cette leçon">
                        <span>
                          <IconButton
                            aria-label={`Retirer la leçon ${moduleIndex + 1}.${lessonIndex + 1}`}
                            onClick={() => removeLesson(moduleIndex, lessonIndex)}
                            disabled={module.lessons.length === 1}
                          >
                            <DeleteOutlined />
                          </IconButton>
                        </span>
                      </Tooltip>
                    </Stack>
                  </Box>
                ))}
              </Stack>
            </Paper>
          ))}
        </Stack>
      </Box>

      {outline.model && (
        <Typography variant="body2" color="text.secondary">
          Plan proposé par le modèle {outline.model}. Une IA peut se tromper : relisez-le avant de créer le cours.
        </Typography>
      )}
      {create.isError && <Alert severity="error">{parseApiError(create.error).message}</Alert>}
      <Stack direction="row" spacing={1.5} sx={{ flexWrap: 'wrap', rowGap: 1 }}>
        <Button variant="contained" disabled={!complete || create.isPending} onClick={() => create.mutate()} data-testid="ai-course-create">
          Créer le brouillon
        </Button>
        <Button onClick={onRestart} disabled={create.isPending}>
          Recommencer
        </Button>
      </Stack>
    </Stack>
  );
}

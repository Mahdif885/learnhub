import CheckCircle from '@mui/icons-material/CheckCircle';
import RadioButtonUnchecked from '@mui/icons-material/RadioButtonUnchecked';
import { Box, Link, Paper, Stack, Typography } from '@mui/material';
import { visuallyHidden } from '../../lib/a11y';
import type { CourseReadiness, ReadinessKey } from '../../types/course';

type Tab = 'program' | 'info';

/** What each point asks for, and the tab where it is done. */
const POINTS: Record<ReadinessKey, { label: string; hint: string; tab: Tab }> = {
  HAS_LESSON: { label: 'Au moins une leçon', hint: 'Ajoutez un module, puis une leçon.', tab: 'program' },
  MEDIA_COMPLETE: {
    label: 'Chaque vidéo ou document a son fichier',
    hint: 'Ouvrez la leçon concernée et ajoutez son fichier.',
    tab: 'program',
  },
  SHORT_DESCRIPTION: { label: 'Une phrase d’accroche', hint: 'Elle s’affiche sur la carte du cours dans le catalogue.', tab: 'info' },
  DESCRIPTION: { label: 'Une description détaillée', hint: 'À qui s’adresse le cours, ce qu’on y fait.', tab: 'info' },
  COVER: { label: 'Une image de couverture', hint: 'Un cours avec image attire davantage dans le catalogue.', tab: 'info' },
  CATEGORY: { label: 'Une catégorie', hint: 'Pour que le cours apparaisse dans les filtres du catalogue.', tab: 'info' },
  OBJECTIVES: { label: 'Au moins trois objectifs', hint: 'Ce que l’apprenant saura faire à la fin.', tab: 'info' },
  QUIZ: { label: 'Un quiz avec des questions', hint: 'Pour vérifier les acquis ; l’IA peut proposer les questions.', tab: 'program' },
  PREVIEW: { label: 'Une leçon en aperçu gratuit', hint: 'Les visiteurs peuvent l’ouvrir avant de s’inscrire.', tab: 'program' },
};

const TAB_LABELS: Record<Tab, string> = { program: 'Programme', info: 'Informations' };

/**
 * "Prêt à publier ?" for a draft course: nine points, two of them required. The required ones block the
 * "Publier" button; the others are advice.
 */
export function PublishChecklist({ readiness, onOpenTab }: { readiness: CourseReadiness; onOpenTab: (tab: Tab) => void }) {
  const required = readiness.items.filter((item) => item.required && !item.done).length;
  return (
    <Paper variant="outlined" component="section" aria-labelledby="publish-checklist" sx={{ p: { xs: 2, sm: 2.5 }, mb: 3 }} data-testid="publish-checklist">
      <Stack direction={{ xs: 'column', sm: 'row' }} spacing={{ xs: 0.5, sm: 2 }} sx={{ justifyContent: 'space-between', alignItems: { sm: 'baseline' }, mb: 0.5 }}>
        <Typography variant="h5" component="h2" id="publish-checklist">
          Prêt à publier ?
        </Typography>
        <Typography sx={{ fontWeight: 600 }} data-testid="publish-checklist-count">
          {readiness.done} points sur {readiness.total}
        </Typography>
      </Stack>
      <Typography color="text.secondary" sx={{ mb: 2 }}>
        {required > 0
          ? 'Les points obligatoires sont à terminer pour pouvoir publier. Les autres sont des conseils.'
          : readiness.done === readiness.total
            ? 'Tout est en place : vous pouvez publier le cours.'
            : 'Vous pouvez publier. Les points restants sont des conseils pour une page de cours plus convaincante.'}
      </Typography>
      <Box
        component="ul"
        sx={{ listStyle: 'none', m: 0, p: 0, display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1fr 1fr' }, columnGap: 3, rowGap: 1.25 }}
      >
        {readiness.items.map((item) => {
          const point = POINTS[item.key];
          return (
            <Stack component="li" key={item.key} direction="row" spacing={1.25} sx={{ alignItems: 'flex-start', minWidth: 0 }} data-testid={`ready-${item.key}`}>
              {item.done ? (
                <CheckCircle sx={{ color: 'success.main', fontSize: 22, mt: '1px' }} aria-hidden />
              ) : (
                <RadioButtonUnchecked sx={{ color: item.required ? 'error.main' : 'text.disabled', fontSize: 22, mt: '1px' }} aria-hidden />
              )}
              <Box sx={{ minWidth: 0 }}>
                <Typography sx={{ fontWeight: item.done ? 400 : 600 }}>
                  {point.label}
                  <Box component="span" sx={{ color: 'text.secondary', fontWeight: 400 }}>
                    {item.done ? ' (fait)' : item.required ? ' (obligatoire)' : ' (conseillé)'}
                  </Box>
                </Typography>
                {!item.done && (
                  <Typography variant="body2" color="text.secondary">
                    {point.hint}{' '}
                    {/* position: relative keeps the hidden text inside the link (no horizontal scroll on mobile) */}
                    <Link component="button" type="button" onClick={() => onOpenTab(point.tab)} sx={{ verticalAlign: 'baseline', position: 'relative' }}>
                      Onglet {TAB_LABELS[point.tab]}
                      <Box component="span" sx={visuallyHidden}>
                        {' '}
                        : {point.label}
                      </Box>
                    </Link>
                  </Typography>
                )}
              </Box>
            </Stack>
          );
        })}
      </Box>
    </Paper>
  );
}

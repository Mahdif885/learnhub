import { useTranslation } from 'react-i18next';
import AutoAwesome from '@mui/icons-material/AutoAwesome';
import BoltOutlined from '@mui/icons-material/BoltOutlined';
import InsightsOutlined from '@mui/icons-material/InsightsOutlined';
import PlayCircleOutlined from '@mui/icons-material/PlayCircleOutlined';
import QuizOutlined from '@mui/icons-material/QuizOutlined';
import VerifiedOutlined from '@mui/icons-material/VerifiedOutlined';
import WorkspacePremiumOutlined from '@mui/icons-material/WorkspacePremiumOutlined';
import { Box, Button, Link, Paper, Stack, Typography } from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import type { ReactNode } from 'react';
import { Link as RouterLink } from 'react-router-dom';
import { catalogApi, publicApi } from '../api/courses';
import { CourseCard } from '../components/course/CourseCard';
import { LearningPath } from '../components/LearningPath';
import { FaqSection } from '../components/FaqSection';
import { Logo } from '../components/Logo';
import { LanguageMenu } from '../components/LanguageMenu';
import { formatPrice } from '../lib/format';
import { usePaymentConfig } from '../lib/usePaymentConfig';
import { tokens } from '../theme/theme';

const STEPS = [
  { title: 'Choisissez un cours', text: 'Parcourez le catalogue par catégorie et par niveau, et inscrivez-vous en un clic.' },
  { title: 'Suivez les leçons', text: 'Vidéos, documents et textes, à votre rythme. La plateforme retient où vous vous êtes arrêté.' },
  { title: 'Validez par des quiz', text: 'Chaque module se termine par un quiz corrigé instantanément, avec des explications.' },
  { title: 'Obtenez le certificat', text: 'À 100 %, un certificat PDF à votre nom, vérifiable par un employeur grâce à son QR code.' },
];

const FEATURES: { icon: ReactNode; title: string; text: string }[] = [
  {
    icon: <AutoAwesome />,
    title: 'Un tuteur IA dans chaque leçon',
    text: 'Posez vos questions sur le cours à tout moment : il répond à partir du contenu de la formation.',
  },
  {
    icon: <QuizOutlined />,
    title: 'Des quiz notés instantanément',
    text: 'Questions à choix unique, multiple ou vrai/faux, minuteur, plusieurs tentatives et correction détaillée.',
  },
  {
    icon: <InsightsOutlined />,
    title: 'Une progression visible',
    text: 'Tableau de bord, temps passé, scores : vous savez toujours où vous en êtes. Les formateurs aussi, en direct.',
  },
  {
    icon: <VerifiedOutlined />,
    title: 'Des certificats vérifiables',
    text: 'Chaque certificat porte un code unique et un QR code qui ouvre une page de vérification publique.',
  },
];

const number = new Intl.NumberFormat('fr-FR');

/** Public home page, shown at "/" to visitors who are not signed in. */
export function LandingPage() {
  const { t } = useTranslation();
  const stats = useQuery({ queryKey: ['public-stats'], queryFn: publicApi.stats, staleTime: 60_000 });
  const config = usePaymentConfig();
  const latest = useQuery({ queryKey: ['landing-courses'], queryFn: () => catalogApi.search({ page: 0, size: 6 }) });

  return (
    <Box sx={{ bgcolor: 'background.default', minHeight: '100dvh' }}>
      {/* Header */}
      <Box component="header" sx={{ borderBottom: 1, borderColor: 'divider', bgcolor: 'background.paper' }}>
        <Stack direction="row" sx={{ maxWidth: 1180, mx: 'auto', px: 2, py: 1.5, alignItems: 'center', gap: 1 }}>
          <Logo />
          <Box sx={{ flex: 1 }} />
          <LanguageMenu color="primary" />
          <Button component={RouterLink} to="/login" data-testid="landing-login">
            {t("Se connecter")}
          </Button>
          <Button component={RouterLink} to="/register" variant="contained" sx={{ display: { xs: 'none', sm: 'inline-flex' } }}>
            {t("Créer un compte")}
          </Button>
        </Stack>
      </Box>

      <Box component="main">
        {/* Hero */}
        <Box sx={{ maxWidth: 1180, mx: 'auto', px: 2, pt: { xs: 5, md: 9 }, pb: { xs: 5, md: 20 } }}>
          <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '7fr 5fr' }, gap: { xs: 5, md: 8 }, alignItems: 'center' }}>
            <Box>
              <Typography sx={{ color: 'primary.main', fontWeight: 600, mb: 1.5 }}>{t("Plateforme de cours en ligne")}</Typography>
              <Typography variant="h1" data-testid="landing-title" sx={{ fontSize: { xs: '2.3rem', md: '3.4rem' }, mb: 2.5 }}>
                {t("Apprenez à votre rythme.")}{' '}
                <Box component="span" sx={{ color: 'primary.main' }}>
                  {t("Prouvez ce que vous savez.")}
                </Box>
              </Typography>
              <Typography sx={{ fontSize: '1.15rem', color: 'text.secondary', maxWidth: 560, mb: 4 }}>
                {t("Des cours en vidéo, documents et textes, des quiz corrigés instantanément, un tuteur IA qui répond à vos questions et un certificat vérifiable à la fin du parcours.")}
              </Typography>
              <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1.5}>
                <Button component={RouterLink} to="/register" variant="contained" size="large">
                  {t("Commencer gratuitement")}
                </Button>
                <Button component={RouterLink} to="/register" variant="outlined" size="large">
                  {t("Je suis formateur")}
                </Button>
              </Stack>
            </Box>

            <Box sx={{ position: 'relative' }}>
              <Paper sx={{ bgcolor: tokens.ink, borderRadius: '20px', p: { xs: 3, sm: 4 } }}>
                <Typography sx={{ color: 'rgba(244,247,246,0.65)', fontSize: '0.9rem', mb: 0.5 }}>{t("Votre parcours")}</Typography>
                <Typography sx={{ color: '#F4F7F6', fontFamily: '"Bricolage Grotesque", sans-serif', fontWeight: 700, fontSize: '1.35rem', mb: 3 }}>
                  {t("Introduction à React")}
                </Typography>
                <LearningPath />
              </Paper>
              <Paper
                variant="outlined"
                aria-hidden
                sx={{
                  position: { xs: 'static', md: 'absolute' },
                  mt: { xs: 2, md: 0 },
                  right: { md: -32 },
                  bottom: { md: -150 },
                  maxWidth: 270,
                  p: 1.75,
                  borderRadius: '14px',
                  boxShadow: '0 12px 32px rgba(23,50,43,0.18)',
                }}
              >
                <Stack direction="row" spacing={1} sx={{ alignItems: 'center', mb: 0.75 }}>
                  <AutoAwesome sx={{ color: tokens.saffron, fontSize: 18 }} />
                  <Typography variant="body2" sx={{ fontWeight: 600 }}>
                    {t("Tuteur IA")}
                  </Typography>
                </Stack>
                <Typography variant="body2" sx={{ fontWeight: 600, mb: 0.5 }}>
                  {t("« Pourquoi ne pas écrire count = count + 1 ? »")}
                </Typography>
                <Typography variant="body2" color="text.secondary">
                  {t("Parce que React doit savoir que l'état a changé pour réafficher le composant : on passe par setCount…")}
                </Typography>
              </Paper>
            </Box>
          </Box>
        </Box>

        {/* Real figures */}
        {stats.data && (
          <Box sx={{ bgcolor: 'background.paper', borderTop: 1, borderBottom: 1, borderColor: 'divider' }}>
            <Box
              component="dl"
              sx={{
                maxWidth: 1180,
                mx: 'auto',
                my: 0,
                px: 2,
                py: 4,
                display: 'grid',
                gridTemplateColumns: { xs: '1fr 1fr', md: 'repeat(4, 1fr)' },
                gap: 3,
              }}
            >
              {[
                { value: stats.data.publishedCourses, one: 'formation en ligne', many: 'formations en ligne' },
                { value: stats.data.trainers, one: 'formateur', many: 'formateurs' },
                { value: stats.data.learners, one: 'apprenant inscrit', many: 'apprenants inscrits' },
                { value: stats.data.certificates, one: 'certificat délivré', many: 'certificats délivrés' },
              ]
                // A young platform shows what it has: no "0 certificat" on the home page
                .filter((s) => s.value > 0)
                .map((s) => ({ value: s.value, label: t(s.value > 1 ? s.many : s.one) }))
                .map((s) => (
                <Box key={s.label} sx={{ display: 'flex', flexDirection: 'column-reverse' }}>
                  <Typography component="dt" color="text.secondary">
                    {s.label}
                  </Typography>
                  <Typography component="dd" sx={{ m: 0, fontFamily: '"Bricolage Grotesque", sans-serif', fontWeight: 700, fontSize: '2.2rem', lineHeight: 1.1 }}>
                    {number.format(s.value)}
                  </Typography>
                </Box>
              ))}
            </Box>
          </Box>
        )}

        {/* Courses */}
        <Section id="cours" title={t("Les dernières formations")} subtitle={t("Développement, données, design, DevOps : de quoi progresser dans votre domaine.")}>
          {latest.data && latest.data.content.length > 0 && (
            <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr', lg: 'repeat(3, 1fr)' }, gap: 2.5 }}>
              {latest.data.content.map((course) => (
                <CourseCard key={course.id} course={course} />
              ))}
            </Box>
          )}
          <Box sx={{ mt: 3 }}>
            <Link component={RouterLink} to="/catalog" sx={{ fontWeight: 600 }}>
              {t("Voir tout le catalogue")}
            </Link>
          </Box>
        </Section>

        {/* How it works */}
        <Box sx={{ bgcolor: tokens.ink }}>
          <Box sx={{ maxWidth: 1180, mx: 'auto', px: 2, py: { xs: 6, md: 8 } }}>
            <Typography variant="h2" sx={{ color: '#F4F7F6', mb: 4 }}>
              {t("Comment ça marche")}
            </Typography>
            <Box
              component="ol"
              sx={{ listStyle: 'none', m: 0, p: 0, display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr', md: 'repeat(4, 1fr)' }, gap: 3 }}
            >
              {STEPS.map((step, i) => (
                <Box component="li" key={step.title}>
                  <Box
                    sx={{
                      width: 40,
                      height: 40,
                      borderRadius: '50%',
                      display: 'grid',
                      placeItems: 'center',
                      mb: 2,
                      fontWeight: 700,
                      bgcolor: i === STEPS.length - 1 ? tokens.saffron : 'rgba(244,247,246,0.12)',
                      color: i === STEPS.length - 1 ? tokens.ink : '#F4F7F6',
                    }}
                  >
                    {i === STEPS.length - 1 ? <WorkspacePremiumOutlined fontSize="small" /> : i + 1}
                  </Box>
                  <Typography sx={{ color: '#F4F7F6', fontWeight: 600, fontSize: '1.1rem', mb: 0.75 }}>{t(step.title)}</Typography>
                  <Typography sx={{ color: 'rgba(244,247,246,0.72)' }}>{t(step.text)}</Typography>
                </Box>
              ))}
            </Box>
          </Box>
        </Box>

        {/* Features */}
        <Section title={t("Tout pour apprendre vraiment")} subtitle={t("Pas seulement des vidéos : un parcours guidé du début à la fin.")}>
          <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr' }, gap: 2.5 }}>
            {FEATURES.map((f) => (
              <Paper key={f.title} variant="outlined" sx={{ p: 3, display: 'flex', gap: 2 }}>
                <Box
                  aria-hidden
                  sx={{ flexShrink: 0, width: 44, height: 44, borderRadius: '12px', display: 'grid', placeItems: 'center', bgcolor: 'action.hover', color: 'primary.main' }}
                >
                  {f.icon}
                </Box>
                <Box>
                  <Typography variant="h5" component="h3" sx={{ mb: 0.5 }}>
                    {t(f.title)}
                  </Typography>
                  <Typography color="text.secondary">{t(f.text)}</Typography>
                </Box>
              </Paper>
            ))}
          </Box>
        </Section>

        {/* Premium */}
        <Box sx={{ maxWidth: 1180, mx: 'auto', px: 2, pb: { xs: 5, md: 6 } }}>
          <Paper
            variant="outlined"
            sx={{ p: { xs: 3, md: 4 }, borderRadius: '20px', borderColor: tokens.saffron, display: 'flex', gap: 3, alignItems: { md: 'center' }, flexDirection: { xs: 'column', md: 'row' } }}
          >
            <Box sx={{ flex: 1 }}>
              <Typography variant="h3" component="h2" sx={{ mb: 1 }}>
                {t("Premium : tous les cours payants")}
              </Typography>
              <Typography color="text.secondary">
                {t("Beaucoup de cours sont gratuits. Pour les autres, achetez-les à l'unité ou prenez Premium")}
                {config.data ? t(', {{price}} par mois', { price: formatPrice(config.data.premiumMonthlyCents, config.data.currency) }) : ''}{t(', sans engagement.')}
              </Typography>
            </Box>
            <Button component={RouterLink} to="/premium" variant="contained" color="secondary" size="large" sx={{ flexShrink: 0 }}>
              {t("Découvrir Premium")}
            </Button>
          </Paper>
        </Box>

        {/* Trainers */}
        <Box sx={{ maxWidth: 1180, mx: 'auto', px: 2, pb: { xs: 6, md: 9 } }}>
          <Paper
            sx={{
              borderRadius: '20px',
              p: { xs: 3, md: 5 },
              background: `linear-gradient(120deg, ${tokens.green}, ${tokens.ink})`,
              display: 'grid',
              gridTemplateColumns: { xs: '1fr', md: '3fr 2fr' },
              gap: 4,
              alignItems: 'center',
            }}
          >
            <Box>
              <Typography variant="h2" sx={{ color: '#F4F7F6', mb: 1.5 }}>
                {t("Vous enseignez ?")}
              </Typography>
              <Typography sx={{ color: 'rgba(244,247,246,0.8)', fontSize: '1.05rem' }}>
                {t("Créez vos cours en quelques minutes : modules, vidéos, PDF, quiz. Suivez la progression de chaque apprenant en direct et repérez ceux qui décrochent.")}
              </Typography>
            </Box>
            <Stack spacing={1.5} sx={{ alignItems: { md: 'flex-end' } }}>
              {[
                { icon: <PlayCircleOutlined />, text: 'Vidéos et documents en streaming' },
                { icon: <BoltOutlined />, text: 'Statistiques en temps réel' },
              ].map((item) => (
                <Stack key={item.text} direction="row" spacing={1} sx={{ color: '#F4F7F6', alignItems: 'center' }}>
                  {item.icon}
                  <Typography>{t(item.text)}</Typography>
                </Stack>
              ))}
              <Button component={RouterLink} to="/register" variant="contained" color="secondary" size="large" sx={{ mt: 1 }}>
                {t("Créer un compte formateur")}
              </Button>
            </Stack>
          </Paper>
        </Box>
      </Box>

      <FaqSection />

      <Box component="footer" sx={{ borderTop: 1, borderColor: 'divider', bgcolor: 'background.paper' }}>
        <Stack
          direction={{ xs: 'column', sm: 'row' }}
          spacing={2}
          sx={{ maxWidth: 1180, mx: 'auto', px: 2, py: 3, alignItems: { sm: 'center' }, justifyContent: 'space-between' }}
        >
          <Logo />
          <Stack direction="row" spacing={3}>
            <Link component={RouterLink} to="/certificates/verify">
              {t("Vérifier un certificat")}
            </Link>
            <Link component={RouterLink} to="/login">
              {t("Se connecter")}
            </Link>
          </Stack>
        </Stack>
      </Box>
    </Box>
  );
}

function Section({ id, title, subtitle, children }: { id?: string; title: string; subtitle: string; children: ReactNode }) {
  return (
    <Box component="section" id={id} sx={{ maxWidth: 1180, mx: 'auto', px: 2, py: { xs: 6, md: 8 } }}>
      <Typography variant="h2" sx={{ mb: 1 }}>
        {title}
      </Typography>
      <Typography color="text.secondary" sx={{ mb: 4, fontSize: '1.05rem' }}>
        {subtitle}
      </Typography>
      {children}
    </Box>
  );
}

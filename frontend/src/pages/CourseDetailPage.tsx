import { useTranslation } from 'react-i18next';
import AllInclusiveOutlined from '@mui/icons-material/AllInclusiveOutlined';
import ArrowBack from '@mui/icons-material/ArrowBack';
import AutoAwesome from '@mui/icons-material/AutoAwesome';
import Check from '@mui/icons-material/Check';
import LanguageOutlined from '@mui/icons-material/LanguageOutlined';
import MenuBookOutlined from '@mui/icons-material/MenuBookOutlined';
import QuizOutlined from '@mui/icons-material/QuizOutlined';
import ScheduleOutlined from '@mui/icons-material/ScheduleOutlined';
import WorkspacePremiumOutlined from '@mui/icons-material/WorkspacePremiumOutlined';
import { Alert, Avatar, Box, Button, Chip, LinearProgress, Link, Paper, Stack, Typography } from '@mui/material';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { type ReactNode, useEffect, useState } from 'react';
import { Link as RouterLink, useLocation, useNavigate, useParams } from 'react-router-dom';
import { parseApiError } from '../api/client';
import { certificateApi } from '../api/certificates';
import { catalogApi } from '../api/courses';
import { goToPayment, paymentApi } from '../api/payments';
import { DownloadCertificateButton } from '../components/certificate/DownloadCertificateButton';
import { useAuth } from '../auth/AuthContext';
import { LevelChip, StatusChip } from '../components/course/CourseChips';
import { CourseCover } from '../components/course/CourseCover';
import { CourseOutline } from '../components/course/CourseOutline';
import { CourseAnnouncements } from '../components/announcement/CourseAnnouncements';
import { RelatedCourses } from '../components/course/RelatedCourses';
import { CourseReviews } from '../components/course/CourseReviews';
import { RatingSummary } from '../components/course/RatingSummary';
import { RichText } from '../components/content/RichText';
import { ErrorState, Loading } from '../components/QueryState';
import { canOpenLesson, orderedLessons } from '../lib/course';
import { courseDuration, formatDate, formatPercent, formatPrice, LANGUAGE_LABELS, plural } from '../lib/format';
import { usePaymentConfig } from '../lib/usePaymentConfig';
import { tokens } from '../theme/theme';

export function CourseDetailPage() {
  const { t } = useTranslation();
  const { slug = '' } = useParams();
  const { user } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const queryClient = useQueryClient();
  const [enrollError, setEnrollError] = useState<string | null>(null);
  const paymentConfig = usePaymentConfig();

  const course = useQuery({ queryKey: ['course', slug], queryFn: () => catalogApi.bySlug(slug) });
  // Links such as /catalog/sql#annonces (from a notification) land on their section once the page is there
  const loaded = Boolean(course.data);
  useEffect(() => {
    if (!loaded || !location.hash) return;
    document.getElementById(location.hash.slice(1))?.scrollIntoView({ block: 'start' });
  }, [loaded, location.hash]);
  const completed = course.data?.progress?.status === 'COMPLETED';
  const certificates = useQuery({ queryKey: ['certificates'], queryFn: certificateApi.mine, enabled: completed });
  const certificate = certificates.data?.find((c) => c.courseId === course.data?.summary.id);

  const enroll = useMutation({
    mutationFn: (courseId: number) => catalogApi.enroll(courseId),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ['course', slug] });
      await queryClient.invalidateQueries({ queryKey: ['enrollments'] });
      const first = course.data && orderedLessons(course.data)[0];
      if (first) navigate(`/learn/${slug}/${first.id}`);
    },
    onError: (error) => setEnrollError(parseApiError(error).message),
  });

  const buy = useMutation({
    mutationFn: (courseId: number) => paymentApi.checkout('COURSE', courseId),
    onSuccess: (result) => goToPayment(result.redirectUrl, navigate),
    onError: (error) => setEnrollError(parseApiError(error).message),
  });

  if (course.isLoading) return <Loading />;
  if (course.isError) return <ErrorState error={course.error} onRetry={() => course.refetch()} />;
  if (!course.data) return null;

  const detail = course.data;
  const { summary } = detail;
  const firstLesson = orderedLessons(detail)[0];
  const duration = courseDuration(summary.totalDurationSeconds, summary.estimatedDurationMinutes);
  const isLearner = user?.role === 'APPRENANT';

  const lessons = detail.modules.flatMap((m) => m.lessons);
  const quizCount = detail.modules.reduce((n, m) => n + m.quizzes.length, 0);
  const videos = lessons.filter((l) => l.type === 'VIDEO').length;
  const documents = lessons.filter((l) => l.type === 'DOCUMENT').length;
  const includes: { icon: ReactNode; text: string }[] = [
    {
      icon: <MenuBookOutlined />,
      text: [plural(summary.lessonCount, 'leçon'), videos && plural(videos, 'vidéo'), documents && plural(documents, 'document')]
        .filter(Boolean)
        .join(', '),
    },
    ...(duration ? [{ icon: <ScheduleOutlined />, text: `${duration} de contenu` }] : []),
    ...(quizCount ? [{ icon: <QuizOutlined />, text: `${plural(quizCount, 'quiz noté', 'quiz notés')}, correction immédiate` }] : []),
    { icon: <AutoAwesome />, text: 'Tuteur IA pour vos questions' },
    { icon: <WorkspacePremiumOutlined />, text: 'Certificat partageable à la fin' },
    ...(summary.priceCents ? [{ icon: <AllInclusiveOutlined />, text: 'Accès à vie après achat, ou inclus dans Premium' }] : []),
    { icon: <LanguageOutlined />, text: `En ${(LANGUAGE_LABELS[summary.language] ?? summary.language).toLowerCase()}` },
  ];
  const showAnnouncements = detail.enrolled || detail.canEdit;
  const sections = [
    ...(showAnnouncements ? [{ id: 'annonces', label: 'Annonces' }] : []),
    { id: 'apropos', label: 'À propos' },
    { id: 'programme', label: 'Programme' },
    { id: 'formateur', label: 'Formateur' },
    { id: 'avis', label: 'Avis' },
  ];

  let action: ReactNode = null;
  if (detail.canEdit) {
    action = (
      <Button variant="contained" component={RouterLink} to={`/studio/courses/${summary.id}`} data-testid="edit-course">
        {t("Modifier le cours")}
      </Button>
    );
  } else if (detail.offer && detail.offer.paid && !detail.offer.canLearn && !(detail.offer.premium && !detail.enrolled)) {
    // Paid course the viewer cannot follow yet (or any more, when their Premium ended)
    action = (
      <Box sx={{ maxWidth: 460 }} data-testid="buy-box">
        {detail.enrolled && (
          <Alert severity="warning" sx={{ mb: 2 }}>
            {t("Vous suiviez ce cours avec Premium, qui est terminé. Votre progression est conservée : achetez le cours ou reprenez Premium pour continuer.")}
          </Alert>
        )}
        <Typography sx={{ fontFamily: '"Bricolage Grotesque", sans-serif', fontWeight: 700, fontSize: '2rem', mb: 1.5 }}>
          {formatPrice(detail.offer.priceCents ?? 0, paymentConfig.data?.currency)}
        </Typography>
        <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1.5}>
          {user ? (
            <Button variant="contained" size="large" disabled={buy.isPending} onClick={() => buy.mutate(summary.id)} data-testid="buy-course">
              {buy.isPending ? 'Redirection…' : 'Acheter ce cours'}
            </Button>
          ) : null}
          <Button variant="outlined" size="large" component={RouterLink} to="/premium">
            Ou avec Premium{paymentConfig.data ? ` (${formatPrice(paymentConfig.data.premiumMonthlyCents, paymentConfig.data.currency)}/mois)` : ''}
          </Button>
        </Stack>
        <Typography variant="body2" color="text.secondary" sx={{ mt: 1 }}>
          {t("Achat unique, accès à vie. Premium ouvre tous les cours payants tant que l'abonnement est actif.")}
        </Typography>
      </Box>
    );
  } else if (detail.enrolled && firstLesson) {
    const progress = detail.progress;
    const resume = progress?.resumeLessonId ?? firstLesson.id;
    const started = (progress?.completedItems ?? 0) > 0;
    action = (
      <Box sx={{ maxWidth: 420 }}>
        {progress && (
          <Box sx={{ mb: 2 }}>
            <Stack direction="row" sx={{ justifyContent: 'space-between', mb: 0.5 }}>
              <Typography sx={{ fontWeight: 600 }}>
                {progress.status === 'COMPLETED' ? 'Cours terminé' : 'Votre progression'}
              </Typography>
              <Typography sx={{ fontWeight: 600 }} data-testid="course-progress">
                {formatPercent(progress.percent)}
              </Typography>
            </Stack>
            <LinearProgress
              variant="determinate"
              value={progress.percent}
              aria-label={`Progression : ${formatPercent(progress.percent)}`}
              sx={{ bgcolor: 'action.hover', '& .MuiLinearProgress-bar': { bgcolor: tokens.saffron } }}
            />
            <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>
              {progress.completedItems} sur {plural(progress.totalItems, 'étape')} : leçons terminées et quiz réussis
              {progress.completedAt && `, terminé le ${formatDate(progress.completedAt)}`}
            </Typography>
          </Box>
        )}
        <Stack direction="row" spacing={1.5} sx={{ flexWrap: 'wrap', rowGap: 1 }}>
          <Button
            variant={certificate ? 'outlined' : 'contained'}
            component={RouterLink}
            to={`/learn/${slug}/${resume}`}
            data-testid="start-course"
          >
            {progress?.status === 'COMPLETED' ? 'Revoir le cours' : started ? 'Continuer le cours' : 'Commencer le cours'}
          </Button>
          {certificate && <DownloadCertificateButton certificate={certificate} variant="contained" />}
        </Stack>
      </Box>
    );
  } else if (isLearner && detail.offer?.paid && detail.offer.premium) {
    action = (
      <Stack direction="row" spacing={1.5} sx={{ alignItems: 'center', flexWrap: 'wrap', rowGap: 1 }}>
        <Button variant="contained" size="large" disabled={enroll.isPending} onClick={() => enroll.mutate(summary.id)} data-testid="enroll">
          {enroll.isPending ? 'Inscription…' : "S'inscrire avec Premium"}
        </Button>
        <Chip label={t("Inclus dans votre abonnement Premium")} color="secondary" />
      </Stack>
    );
  } else if (isLearner) {
    action = (
      <Button
        variant="contained"
        size="large"
        disabled={enroll.isPending}
        onClick={() => enroll.mutate(summary.id)}
        data-testid="enroll"
      >
        {enroll.isPending ? 'Inscription…' : "S'inscrire gratuitement"}
      </Button>
    );
  }

  return (
    <Box sx={{ maxWidth: 1150 }}>
      <Link component={RouterLink} to="/catalog" sx={{ display: 'inline-flex', alignItems: 'center', gap: 0.5, mb: 2 }}>
        <ArrowBack fontSize="small" /> Catalogue
      </Link>

      {summary.status !== 'PUBLISHED' && (
        <Alert severity="info" sx={{ mb: 2 }}>
          {t("Ce cours est un brouillon : seuls vous et les administrateurs pouvez le voir.")}
        </Alert>
      )}

      {/* Header */}
      <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '3fr 2fr' }, gap: { xs: 3, md: 5 }, mb: 4 }}>
        <Box>
          <Stack direction="row" spacing={1} sx={{ mb: 1.5, alignItems: 'center' }}>
            {summary.category && (
              <Link component={RouterLink} to={`/catalog?category=${summary.category.slug}`} sx={{ fontWeight: 600 }}>
                {summary.category.name}
              </Link>
            )}
            {detail.canEdit && <StatusChip status={summary.status} />}
          </Stack>
          <Typography variant="h1" data-testid="course-title" sx={{ mb: 2 }}>
            {summary.title}
          </Typography>
          {summary.shortDescription && (
            <Typography sx={{ fontSize: '1.15rem', mb: 2, maxWidth: 640 }}>{summary.shortDescription}</Typography>
          )}
          <Stack direction="row" spacing={2} sx={{ alignItems: 'center', flexWrap: 'wrap', rowGap: 1, mb: 1.5 }}>
            {summary.ratingCount > 0 ? (
              <Link href="#avis" underline="none" color="inherit">
                <RatingSummary average={summary.ratingAverage} count={summary.ratingCount} size="medium" />
              </Link>
            ) : (
              <Typography color="text.secondary">{t("Nouveau cours")}</Typography>
            )}
            <Typography color="text.secondary">{plural(summary.enrollmentCount, 'apprenant inscrit', 'apprenants inscrits')}</Typography>
          </Stack>
          <Typography color="text.secondary" sx={{ mb: 1 }}>
            {t("Par")}{' '}
            <Link component={RouterLink} to={`/trainers/${summary.trainer.id}`} sx={{ fontWeight: 600 }}>
              {summary.trainer.firstName} {summary.trainer.lastName}
            </Link>
          </Typography>
          <Stack direction="row" spacing={1.5} sx={{ alignItems: 'center', flexWrap: 'wrap', rowGap: 1, mb: 3 }}>
            <LevelChip level={summary.level} />
            <Typography variant="body2" color="text.secondary">
              Mis à jour le {formatDate(summary.updatedAt)}
            </Typography>
          </Stack>
          {enrollError && (
            <Alert severity="error" sx={{ mb: 2 }}>
              {enrollError}
            </Alert>
          )}
          {action}
          {!user && (
            <Stack direction="row" spacing={1.5} sx={{ alignItems: 'center', flexWrap: 'wrap', rowGap: 1, mt: detail.offer?.paid ? 2 : 0 }}>
              <Button variant="contained" size="large" component={RouterLink} to="/register" data-testid="guest-enroll">
                {detail.offer?.paid ? 'Créer un compte pour acheter' : "S'inscrire gratuitement"}
              </Button>
              <Typography color="text.secondary">
                {t("Déjà un compte ?")}{' '}
                <Link component={RouterLink} to="/login" state={{ from: location.pathname }}>
                  {t("Connectez-vous")}
                </Link>
              </Typography>
            </Stack>
          )}
        </Box>
        <Paper variant="outlined" sx={{ overflow: 'hidden', alignSelf: 'start' }}>
          <CourseCover id={summary.id} title={summary.title} thumbnailUrl={summary.thumbnailUrl} category={summary.category?.slug} height={180} />
          <Box sx={{ p: 2.5 }}>
            <Typography sx={{ fontWeight: 600, mb: 1.5 }}>{t("Ce cours comprend")}</Typography>
            <Stack component="ul" spacing={1.25} sx={{ listStyle: 'none', m: 0, p: 0 }}>
              {includes.map((item) => (
                <Stack component="li" key={item.text} direction="row" spacing={1.5} sx={{ alignItems: 'center' }}>
                  <Box aria-hidden sx={{ color: 'primary.main', display: 'flex', '& svg': { fontSize: 20 } }}>
                    {item.icon}
                  </Box>
                  <Typography>{item.text}</Typography>
                </Stack>
              ))}
            </Stack>
          </Box>
        </Paper>
      </Box>

      {/* Section navigation */}
      <Box
        component="nav"
        aria-label={t("Sections du cours")}
        sx={{
          position: 'sticky',
          top: 64,
          zIndex: 2,
          bgcolor: 'background.default',
          borderBottom: 1,
          borderColor: 'divider',
          mb: 4,
          display: 'flex',
          gap: { xs: 0.5, sm: 1.5 },
          overflowX: 'auto',
        }}
      >
        {sections.map((section) => (
          <Button key={section.id} href={`#${section.id}`} color="inherit" sx={{ borderRadius: 0, py: 1.5, flexShrink: 0 }}>
            {section.label}
          </Button>
        ))}
      </Box>

      <Box sx={{ maxWidth: 820, '& > section': { scrollMarginTop: 130, mb: 6 } }}>
        {showAnnouncements && (
          <Box component="section" id="annonces" aria-labelledby="announcements-title">
            <Typography id="announcements-title" variant="h3" component="h2" sx={{ mb: 2.5 }}>
              {t("Annonces du formateur")}
            </Typography>
            <CourseAnnouncements courseId={summary.id} />
          </Box>
        )}
        <Box component="section" id="apropos" aria-labelledby="about-title">
          <Typography id="about-title" variant="h3" component="h2" sx={{ mb: 2.5 }}>
            {t("À propos de ce cours")}
          </Typography>
          {detail.objectives.length > 0 && (
            <Paper variant="outlined" sx={{ p: { xs: 2, sm: 3 }, mb: 3 }}>
              <Typography variant="h4" component="h3" sx={{ mb: 2 }}>
                {t("Ce que vous allez apprendre")}
              </Typography>
              <Box
                component="ul"
                data-testid="course-objectives"
                sx={{ listStyle: 'none', m: 0, p: 0, display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr' }, gap: 1.5 }}
              >
                {detail.objectives.map((objective) => (
                  <Stack component="li" key={objective} direction="row" spacing={1.25}>
                    <Check sx={{ color: 'primary.main', mt: 0.25, flexShrink: 0 }} aria-hidden />
                    <Typography>{objective}</Typography>
                  </Stack>
                ))}
              </Box>
            </Paper>
          )}
          {detail.skills.length > 0 && (
            <Box sx={{ mb: 3 }}>
              <Typography variant="h4" component="h3" sx={{ mb: 1.5 }}>
                {t("Compétences acquises")}
              </Typography>
              <Stack direction="row" sx={{ flexWrap: 'wrap', gap: 1 }} data-testid="course-skills">
                {detail.skills.map((skill) => (
                  <Chip
                    key={skill}
                    label={skill}
                    component={RouterLink}
                    to={`/catalog?q=${encodeURIComponent(skill)}`}
                    clickable
                    variant="outlined"
                    aria-label={`${skill} : voir les cours`}
                  />
                ))}
              </Stack>
            </Box>
          )}
          {detail.description && <RichText text={detail.description} />}
        </Box>

        <Box component="section" id="programme" aria-labelledby="program-title">
          <Typography id="program-title" variant="h3" component="h2" sx={{ mb: 1 }}>
            {t("Programme")}
          </Typography>
          <Typography color="text.secondary" sx={{ mb: 2.5 }}>
            {[plural(summary.moduleCount, 'module'), plural(summary.lessonCount, 'leçon'), quizCount && plural(quizCount, 'quiz', 'quiz'), duration]
              .filter(Boolean)
              .join(' · ')}
          </Typography>
          <CourseOutline
            slug={slug}
            modules={detail.modules}
            completedLessonIds={detail.progress?.completedLessonIds}
            passedQuizIds={detail.progress?.passedQuizIds}
            canOpen={(lesson) => canOpenLesson(detail, lesson)}
          />
        </Box>

        <Box component="section" id="formateur" aria-labelledby="trainer-title">
          <Typography id="trainer-title" variant="h3" component="h2" sx={{ mb: 2.5 }}>
            {t("Votre formateur")}
          </Typography>
          <Stack direction="row" spacing={2} sx={{ alignItems: 'flex-start' }}>
            <Avatar sx={{ width: 64, height: 64, bgcolor: 'primary.main', fontSize: '1.4rem' }} aria-hidden>
              {summary.trainer.firstName[0]}
              {summary.trainer.lastName[0]}
            </Avatar>
            <Box>
              <Typography variant="h4" component="p">
                <Link component={RouterLink} to={`/trainers/${summary.trainer.id}`} color="inherit" underline="hover" data-testid="trainer-link">
                  {summary.trainer.firstName} {summary.trainer.lastName}
                </Link>
              </Typography>
              <Typography color="text.secondary" sx={{ mb: 1 }}>
                {plural(detail.trainerStats.courses, 'cours publié', 'cours publiés')} ·{' '}
                {plural(detail.trainerStats.learners, 'apprenant', 'apprenants')}
              </Typography>
              {summary.trainer.bio && <Typography sx={{ mb: 1 }}>{summary.trainer.bio}</Typography>}
              <Link component={RouterLink} to={`/trainers/${summary.trainer.id}`} sx={{ fontWeight: 600 }}>
                {t("Voir tous ses cours et avis")}
              </Link>
            </Box>
          </Stack>
        </Box>

        <Box component="section" id="avis" aria-labelledby="reviews-title">
          <Typography id="reviews-title" variant="h3" component="h2" sx={{ mb: 2.5 }}>
            {t("Avis des apprenants")}
          </Typography>
          <CourseReviews courseId={summary.id} slug={slug} />
        </Box>
      </Box>

      <RelatedCourses slug={slug} />

      {!detail.enrolled && !detail.canEdit && (isLearner || !user) && !detail.offer?.paid && (
        <Paper sx={{ p: { xs: 3, md: 4 }, borderRadius: '16px', bgcolor: tokens.ink, maxWidth: 820 }}>
          <Typography variant="h3" component="p" sx={{ color: '#F4F7F6', mb: 1 }}>
            {t("Prêt à commencer ?")}
          </Typography>
          <Typography sx={{ color: 'rgba(244,247,246,0.75)', mb: 2.5 }}>
            {t("Inscription gratuite, à votre rythme, avec un certificat à la fin.")}
          </Typography>
          {user ? (
            <Button variant="contained" color="secondary" size="large" disabled={enroll.isPending} onClick={() => enroll.mutate(summary.id)}>
              {t("S'inscrire gratuitement")}
            </Button>
          ) : (
            <Button variant="contained" color="secondary" size="large" component={RouterLink} to="/register">
              {t("Créer un compte gratuit")}
            </Button>
          )}
        </Paper>
      )}
    </Box>
  );
}

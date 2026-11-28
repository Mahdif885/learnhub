import ArrowBack from '@mui/icons-material/ArrowBack';
import MenuBookOutlined from '@mui/icons-material/MenuBookOutlined';
import PeopleAltOutlined from '@mui/icons-material/PeopleAltOutlined';
import StarRounded from '@mui/icons-material/StarRounded';
import { Avatar, Box, Chip, Link, Paper, Rating, Stack, Typography } from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import type { ReactNode } from 'react';
import { Link as RouterLink, useParams } from 'react-router-dom';
import { trainerProfileApi } from '../api/extras';
import { CourseCard } from '../components/course/CourseCard';
import { ErrorState, Loading } from '../components/QueryState';
import { formatDate } from '../lib/format';
import { tokens } from '../theme/theme';

const one = new Intl.NumberFormat('fr-FR', { minimumFractionDigits: 1, maximumFractionDigits: 1 });
const whole = new Intl.NumberFormat('fr-FR');

/** A trainer's public page: who they are, what they teach, what learners say. Open to visitors. */
export function TrainerProfilePage() {
  const { id = '' } = useParams();
  const profile = useQuery({ queryKey: ['trainer-profile', id], queryFn: () => trainerProfileApi.get(Number(id)) });

  if (profile.isLoading) return <Loading />;
  if (profile.isError) return <ErrorState error={profile.error} onRetry={() => profile.refetch()} />;
  if (!profile.data) return null;
  const t = profile.data;
  const name = `${t.firstName} ${t.lastName}`;

  return (
    <Box sx={{ maxWidth: 1200 }}>
      <Link component={RouterLink} to="/catalog" sx={{ display: 'inline-flex', alignItems: 'center', gap: 0.5, mb: 2 }}>
        <ArrowBack fontSize="small" /> Catalogue
      </Link>

      <Paper
        sx={{
          p: { xs: 3, md: 5 },
          mb: 4,
          borderRadius: '20px',
          color: '#F4F7F6',
          background: `linear-gradient(135deg, ${tokens.ink} 0%, #1D4A3C 60%, ${tokens.green} 100%)`,
          position: 'relative',
          overflow: 'hidden',
        }}
      >
        <Box
          aria-hidden
          sx={{ position: 'absolute', right: -60, top: -60, width: 240, height: 240, borderRadius: '50%', border: `28px solid ${tokens.saffron}`, opacity: 0.18 }}
        />
        <Stack direction={{ xs: 'column', sm: 'row' }} spacing={3} sx={{ alignItems: { sm: 'center' }, position: 'relative' }}>
          <Avatar
            sx={{ width: 104, height: 104, fontSize: '2.4rem', bgcolor: tokens.saffron, color: tokens.ink, fontWeight: 700, border: '4px solid rgba(255,255,255,0.15)' }}
            aria-hidden
          >
            {t.firstName[0]}
            {t.lastName[0]}
          </Avatar>
          <Box sx={{ minWidth: 0 }}>
            <Typography sx={{ color: tokens.saffron, fontWeight: 700, letterSpacing: '0.08em', textTransform: 'uppercase', fontSize: '0.8rem' }}>
              Formateur
            </Typography>
            <Typography variant="h1" sx={{ color: 'inherit', fontSize: { xs: '2rem', md: '2.8rem' }, overflowWrap: 'anywhere' }} data-testid="trainer-name">
              {name}
            </Typography>
            <Typography sx={{ color: 'rgba(244,247,246,0.75)' }}>Sur LearnHub depuis le {formatDate(t.memberSince)}</Typography>
          </Box>
        </Stack>

        <Box
          component="dl"
          sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr 1fr', md: 'repeat(4, auto)' }, justifyContent: 'start', columnGap: { xs: 2, md: 6 }, rowGap: 2, m: 0, mt: 4, position: 'relative' }}
        >
          <Figure icon={<MenuBookOutlined />} value={whole.format(t.courseCount)} label={t.courseCount > 1 ? 'cours publiés' : 'cours publié'} />
          <Figure icon={<PeopleAltOutlined />} value={whole.format(t.learners)} label={t.learners > 1 ? 'apprenants' : 'apprenant'} />
          <Figure
            icon={<StarRounded sx={{ color: tokens.saffron }} />}
            value={t.ratingAverage === null ? '–' : one.format(t.ratingAverage)}
            label="note moyenne"
          />
          <Figure icon={null} value={whole.format(t.ratingCount)} label="avis" />
        </Box>
      </Paper>

      <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '2fr 1fr' }, gap: 4, mb: 5 }}>
        <Box component="section" aria-labelledby="about-title">
          <Typography variant="h3" component="h2" id="about-title" sx={{ mb: 1.5 }}>
            À propos
          </Typography>
          <Typography sx={{ whiteSpace: 'pre-line', maxWidth: '68ch' }} color={t.bio ? 'text.primary' : 'text.secondary'}>
            {t.bio ?? `${t.firstName} n'a pas encore rédigé de présentation.`}
          </Typography>
        </Box>
        {t.skills.length > 0 && (
          <Box component="section" aria-labelledby="skills-title">
            <Typography variant="h5" component="h2" id="skills-title" sx={{ mb: 1.5 }}>
              Compétences enseignées
            </Typography>
            <Stack direction="row" useFlexGap spacing={1} sx={{ flexWrap: 'wrap' }}>
              {t.skills.map((skill) => (
                <Chip key={skill} label={skill} component={RouterLink} to={`/catalog?q=${encodeURIComponent(skill)}`} clickable variant="outlined" />
              ))}
            </Stack>
          </Box>
        )}
      </Box>

      <Box component="section" aria-labelledby="courses-title" sx={{ mb: 5 }}>
        <Typography variant="h3" component="h2" id="courses-title" sx={{ mb: 2 }}>
          Les cours de {t.firstName}
        </Typography>
        {t.courses.length === 0 ? (
          <Typography color="text.secondary">Aucun cours publié pour le moment.</Typography>
        ) : (
          <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, 1fr)', lg: 'repeat(3, 1fr)' }, gap: 2.5 }}>
            {t.courses.map((course) => (
              <CourseCard key={course.id} course={course} />
            ))}
          </Box>
        )}
      </Box>

      {t.reviews.length > 0 && (
        <Box component="section" aria-labelledby="trainer-reviews-title">
          <Typography variant="h3" component="h2" id="trainer-reviews-title" sx={{ mb: 2 }}>
            Ce qu'en disent les apprenants
          </Typography>
          <Box component="ul" sx={{ listStyle: 'none', p: 0, m: 0, display: 'grid', gridTemplateColumns: { xs: '1fr', md: 'repeat(2, 1fr)' }, gap: 2 }}>
            {t.reviews.map(({ review, courseTitle, courseSlug }) => (
              <Paper component="li" variant="outlined" key={review.id} sx={{ p: 2.5 }}>
                <Rating value={review.rating} readOnly size="small" sx={{ '& .MuiRating-iconFilled': { color: tokens.saffron } }} aria-label={`${review.rating} sur 5`} />
                <Typography sx={{ my: 1, overflowWrap: 'anywhere' }}>« {review.comment} »</Typography>
                <Typography variant="body2" color="text.secondary">
                  {review.authorName}, sur{' '}
                  <Link component={RouterLink} to={`/catalog/${courseSlug}`}>
                    {courseTitle}
                  </Link>
                </Typography>
              </Paper>
            ))}
          </Box>
        </Box>
      )}
    </Box>
  );
}

function Figure({ icon, value, label }: { icon: ReactNode; value: string; label: string }) {
  // dt before dd in the markup, the figure above its label on screen
  return (
    <Box sx={{ display: 'flex', flexDirection: 'column-reverse' }}>
      <Box component="dt" sx={{ color: 'rgba(244,247,246,0.75)', fontSize: '0.9rem' }}>
        {label}
      </Box>
      <Box component="dd" sx={{ m: 0, display: 'flex', alignItems: 'center', gap: 1, fontFamily: '"Bricolage Grotesque", sans-serif', fontWeight: 700, fontSize: '1.8rem', lineHeight: 1.1 }}>
        {icon && (
          <Box component="span" aria-hidden sx={{ display: 'inline-flex', opacity: 0.85 }}>
            {icon}
          </Box>
        )}
        {value}
      </Box>
    </Box>
  );
}

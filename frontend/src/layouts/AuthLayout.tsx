import { useTranslation } from 'react-i18next';
import { Box, Typography } from '@mui/material';
import { Outlet } from 'react-router-dom';
import { LearningPath } from '../components/LearningPath';
import { Logo } from '../components/Logo';
import { LanguageMenu } from '../components/LanguageMenu';
import { tokens } from '../theme/theme';

/** Split screen: the learning path on the left (hidden on phones), the form on the right. */
export function AuthLayout() {
  const { t } = useTranslation();
  return (
    <Box sx={{ minHeight: '100dvh', display: 'grid', gridTemplateColumns: { xs: '1fr', md: '5fr 6fr' } }}>
      <Box
        component="aside"
        sx={{
          display: { xs: 'none', md: 'flex' },
          flexDirection: 'column',
          justifyContent: 'space-between',
          bgcolor: tokens.ink,
          px: 6,
          py: 5,
        }}
      >
        <Logo inverted />
        <Box sx={{ maxWidth: 380 }}>
          <Typography variant="h2" sx={{ color: '#F4F7F6', mb: 1.5 }}>
            {t("Chaque leçon vous rapproche du certificat.")}
          </Typography>
          <Typography sx={{ color: 'rgba(244,247,246,0.7)', mb: 5 }}>
            {t("Suivez vos cours à votre rythme, validez chaque module par un quiz et voyez votre progression en temps réel.")}
          </Typography>
          <LearningPath />
        </Box>
        <Typography sx={{ color: 'rgba(244,247,246,0.7)', fontSize: '0.85rem' }}>
          {t("Plateforme d'apprentissage en ligne")}
        </Typography>
      </Box>

      <Box component="main" sx={{ display: 'flex', flexDirection: 'column', px: { xs: 2, sm: 6 }, py: { xs: 3, sm: 5 } }}>
        <Box sx={{ display: 'flex', alignItems: 'center', mb: { xs: 4, md: 0 } }}>
          <Box sx={{ display: { xs: 'block', md: 'none' } }}>
            <Logo />
          </Box>
          <Box sx={{ flex: 1 }} />
          <LanguageMenu color="primary" />
        </Box>
        <Box sx={{ flex: 1, display: 'flex', alignItems: 'center' }}>
          <Box sx={{ width: '100%', maxWidth: 420, mx: 'auto' }}>
            <Outlet />
          </Box>
        </Box>
      </Box>
    </Box>
  );
}

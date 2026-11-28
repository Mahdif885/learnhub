import AdminPanelSettingsOutlined from '@mui/icons-material/AdminPanelSettingsOutlined';
import DarkModeOutlined from '@mui/icons-material/DarkModeOutlined';
import DiamondOutlined from '@mui/icons-material/DiamondOutlined';
import ReceiptLongOutlined from '@mui/icons-material/ReceiptLongOutlined';
import ExploreOutlined from '@mui/icons-material/ExploreOutlined';
import WorkspacePremiumOutlined from '@mui/icons-material/WorkspacePremiumOutlined';
import HomeOutlined from '@mui/icons-material/HomeOutlined';
import LightModeOutlined from '@mui/icons-material/LightModeOutlined';
import MenuIcon from '@mui/icons-material/Menu';
import MenuBookOutlined from '@mui/icons-material/MenuBookOutlined';
import VideoLibraryOutlined from '@mui/icons-material/VideoLibraryOutlined';
import QuestionAnswerOutlined from '@mui/icons-material/QuestionAnswerOutlined';
import {
  AppBar,
  Avatar,
  Box,
  Divider,
  Drawer,
  Button,
  IconButton,
  List,
  ListItemButton,
  ListItemIcon,
  ListItemText,
  Menu,
  MenuItem,
  Toolbar,
  Tooltip,
  Typography,
  useColorScheme,
} from '@mui/material';
import { useState, type ReactNode } from 'react';
import { Link as RouterLink, NavLink, Outlet, useLocation } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { LanguageMenu } from '../components/LanguageMenu';
import { VerifyEmailBanner } from '../components/VerifyEmailBanner';
import { useAuth } from '../auth/AuthContext';
import { Logo } from '../components/Logo';
import { NotificationBell } from '../components/dashboard/NotificationBell';
import { RealtimeStatus } from '../components/RealtimeStatus';
import { ROLE_LABELS, type Role } from '../types';

const DRAWER_WIDTH = 248;

interface NavItem {
  to: string;
  label: string;
  icon: ReactNode;
  roles?: Role[];
}

const NAV: NavItem[] = [
  { to: '/', label: 'Tableau de bord', icon: <HomeOutlined /> },
  { to: '/catalog', label: 'Catalogue', icon: <ExploreOutlined /> },
  { to: '/my-courses', label: 'Mes cours', icon: <MenuBookOutlined />, roles: ['APPRENANT'] },
  { to: '/certificates', label: 'Mes certificats', icon: <WorkspacePremiumOutlined />, roles: ['APPRENANT'] },
  { to: '/premium', label: 'Premium', icon: <DiamondOutlined />, roles: ['APPRENANT'] },
  { to: '/purchases', label: 'Mes achats', icon: <ReceiptLongOutlined />, roles: ['APPRENANT'] },
  { to: '/studio', label: 'Mes formations', icon: <VideoLibraryOutlined />, roles: ['FORMATEUR', 'ADMIN'] },
  { to: '/studio/questions', label: 'Questions', icon: <QuestionAnswerOutlined />, roles: ['FORMATEUR', 'ADMIN'] },
  { to: '/admin', label: 'Administration', icon: <AdminPanelSettingsOutlined />, roles: ['ADMIN'] },
];

export function AppLayout() {
  const { user, logout } = useAuth();
  const { mode, systemMode, setMode } = useColorScheme();
  const location = useLocation();
  const [mobileOpen, setMobileOpen] = useState(false);
  const [menuAnchor, setMenuAnchor] = useState<HTMLElement | null>(null);

  // Visitors can browse the catalog and course pages: a reduced menu and sign-in buttons
  const items = user
    ? NAV.filter((item) => !item.roles || item.roles.includes(user.role))
    : [{ to: '/', label: 'Accueil', icon: <HomeOutlined /> }, NAV[1]!, { to: '/premium', label: 'Premium', icon: <DiamondOutlined /> }];
  const { t } = useTranslation();
  const effectiveMode = mode === 'system' ? systemMode : mode;
  // The most specific item wins: /studio/questions highlights "Questions", not "Mes formations"
  const activeTo = items
    .filter((item) => (item.to === '/' ? location.pathname === '/' : location.pathname.startsWith(item.to)))
    .sort((a, b) => b.to.length - a.to.length)[0]?.to;

  const navigation = (
    <Box sx={{ display: 'flex', flexDirection: 'column', height: '100%' }}>
      <Toolbar sx={{ px: 2.5 }}>
        <Logo />
      </Toolbar>
      <List component="nav" aria-label={t('Navigation principale')} sx={{ px: 1.5, py: 1 }}>
        {items.map((item) => {
          const active = item.to === activeTo;
          return (
            <ListItemButton
              key={item.to}
              component={NavLink}
              to={item.to}
              selected={active}
              onClick={() => setMobileOpen(false)}
              sx={{
                borderRadius: 2,
                mb: 0.5,
                '&.Mui-selected': { bgcolor: 'action.selected', fontWeight: 600 },
              }}
            >
              <ListItemIcon sx={{ minWidth: 38, color: active ? 'primary.main' : 'text.secondary' }}>{item.icon}</ListItemIcon>
              <ListItemText primary={t(item.label)} />
            </ListItemButton>
          );
        })}
      </List>
    </Box>
  );

  return (
    <Box sx={{ display: 'flex', minHeight: '100dvh' }}>
      {/* First stop for keyboard users: jump over the header and navigation */}
      <Box
        component="a"
        href="#main-content"
        data-testid="skip-link"
        sx={{
          position: 'fixed',
          left: 16,
          top: -60,
          zIndex: (theme) => theme.zIndex.tooltip + 1,
          px: 2,
          py: 1,
          borderRadius: '8px',
          bgcolor: 'primary.main',
          color: 'primary.contrastText',
          fontWeight: 600,
          textDecoration: 'none',
          '&:focus': { top: 12 },
        }}
      >
        {t('Aller au contenu principal')}
      </Box>
      <AppBar
        position="fixed"
        color="inherit"
        elevation={0}
        sx={{
          width: { md: `calc(100% - ${DRAWER_WIDTH}px)` },
          ml: { md: `${DRAWER_WIDTH}px` },
          borderBottom: 1,
          borderColor: 'divider',
          bgcolor: 'background.default',
        }}
      >
        <Toolbar sx={{ gap: 1 }}>
          <IconButton
            edge="start"
            aria-label={t('Ouvrir le menu')}
            onClick={() => setMobileOpen(true)}
            sx={{ display: { md: 'none' } }}
          >
            <MenuIcon />
          </IconButton>
          <Box sx={{ flex: 1 }} />
          <LanguageMenu />
          {user && <RealtimeStatus />}
          {user && <NotificationBell />}
          <Tooltip title={effectiveMode === 'dark' ? t('Thème clair') : t('Thème sombre')}>
            <IconButton
              aria-label={t('Changer de thème')}
              onClick={() => setMode(effectiveMode === 'dark' ? 'light' : 'dark')}
            >
              {effectiveMode === 'dark' ? <LightModeOutlined /> : <DarkModeOutlined />}
            </IconButton>
          </Tooltip>
          {user ? (
            <>
            <IconButton
              data-testid="user-menu"
              aria-label={t('Mon compte')}
              aria-haspopup="menu"
              onClick={(event) => setMenuAnchor(event.currentTarget)}
            >
              <Avatar sx={{ width: 34, height: 34, bgcolor: 'primary.main', fontSize: '0.9rem' }}>
                {user.firstName[0]}
                {user.lastName[0]}
              </Avatar>
            </IconButton>
            <Menu
              anchorEl={menuAnchor}
              open={Boolean(menuAnchor)}
              onClose={() => setMenuAnchor(null)}
              anchorOrigin={{ vertical: 'bottom', horizontal: 'right' }}
              transformOrigin={{ vertical: 'top', horizontal: 'right' }}
            >
              <Box sx={{ px: 2, py: 1 }}>
                <Typography sx={{ fontWeight: 600 }}>
                  {user.firstName} {user.lastName}
                </Typography>
                <Typography variant="body2" color="text.secondary">
                  {user.email}
                </Typography>
                <Typography variant="body2" color="text.secondary">
                  {t(ROLE_LABELS[user.role])}
                </Typography>
              </Box>
              <Divider />
              <MenuItem component={RouterLink} to="/profile" onClick={() => setMenuAnchor(null)} data-testid="profile-link">
                {t('Mon profil')}
              </MenuItem>
              <MenuItem data-testid="logout" onClick={logout}>
                {t('Se déconnecter')}
              </MenuItem>
            </Menu>
            </>
          ) : (
            <>
              <Button component={RouterLink} to="/login" state={{ from: location.pathname }} data-testid="guest-login">
                {t('Se connecter')}
              </Button>
              <Button component={RouterLink} to="/register" variant="contained" sx={{ display: { xs: 'none', sm: 'inline-flex' } }}>
                {t('Créer un compte')}
              </Button>
            </>
          )}
        </Toolbar>
      </AppBar>

      <Box component="nav" sx={{ width: { md: DRAWER_WIDTH }, flexShrink: { md: 0 } }}>
        <Drawer
          variant="temporary"
          open={mobileOpen}
          onClose={() => setMobileOpen(false)}
          sx={{ display: { xs: 'block', md: 'none' }, '& .MuiDrawer-paper': { width: DRAWER_WIDTH } }}
        >
          {navigation}
        </Drawer>
        <Drawer
          variant="permanent"
          open
          sx={{
            display: { xs: 'none', md: 'block' },
            '& .MuiDrawer-paper': { width: DRAWER_WIDTH, borderRight: 1, borderColor: 'divider' },
          }}
        >
          {navigation}
        </Drawer>
      </Box>

      <Box component="main" id="main-content" tabIndex={-1} sx={{ flex: 1, minWidth: 0, px: { xs: 2, sm: 4 }, py: 3, '&:focus': { outline: 'none' } }}>
        <Toolbar />
        <VerifyEmailBanner />
        <Outlet />
      </Box>
    </Box>
  );
}

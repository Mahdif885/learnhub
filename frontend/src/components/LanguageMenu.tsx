import Check from '@mui/icons-material/Check';
import Translate from '@mui/icons-material/Translate';
import { Button, ListItemIcon, ListItemText, Menu, MenuItem } from '@mui/material';
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { LANGUAGES, languageInfo, setLanguage } from '../i18n';

/** Interface language: Français, English, العربية (right to left). */
export function LanguageMenu({ color = 'inherit' }: { color?: 'inherit' | 'primary' }) {
  const { t, i18n } = useTranslation();
  const [anchor, setAnchor] = useState<HTMLElement | null>(null);
  const current = languageInfo(i18n.language);
  return (
    <>
      <Button
        color={color}
        startIcon={<Translate />}
        onClick={(e) => setAnchor(e.currentTarget)}
        aria-haspopup="menu"
        aria-label={t('Langue : {{language}}', { language: current.label })}
        data-testid="language-menu"
        sx={{ minWidth: 0, fontWeight: 600 }}
      >
        {current.code.toUpperCase()}
      </Button>
      <Menu anchorEl={anchor} open={Boolean(anchor)} onClose={() => setAnchor(null)}>
        {LANGUAGES.map((language) => (
          <MenuItem
            key={language.code}
            lang={language.code}
            selected={language.code === current.code}
            onClick={() => {
              setAnchor(null);
              setLanguage(language.code);
            }}
            data-testid={`language-${language.code}`}
          >
            <ListItemIcon>{language.code === current.code && <Check fontSize="small" />}</ListItemIcon>
            <ListItemText>{language.label}</ListItemText>
          </MenuItem>
        ))}
      </Menu>
    </>
  );
}

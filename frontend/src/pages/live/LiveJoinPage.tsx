import { useTranslation } from 'react-i18next';
import { Box, Button, Paper, TextField, Typography } from '@mui/material';
import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { LiveShell } from './LivePlayPage';

/** /live: type the 6-digit code shown in class. */
export function LiveJoinPage() {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const [code, setCode] = useState('');
  const digits = code.replace(/\D/g, '');
  return (
    <LiveShell>
      <Paper variant="outlined" sx={{ p: 3 }}>
        <Typography variant="h3" component="h1" sx={{ mb: 1 }}>
          {t("Quiz en direct")}
        </Typography>
        <Typography color="text.secondary" sx={{ mb: 3 }}>
          {t("Saisissez le code à 6 chiffres affiché au tableau. Pas besoin de compte.")}
        </Typography>
        <Box
          component="form"
          onSubmit={(e) => {
            e.preventDefault();
            if (digits.length === 6) navigate(`/live/${digits}`);
          }}
        >
          <TextField
            label={t("Code")}
            value={code}
            onChange={(e) => setCode(e.target.value)}
            fullWidth
            autoFocus
            slotProps={{ htmlInput: { inputMode: 'numeric', autoComplete: 'off', maxLength: 7, style: { fontSize: '1.8rem', letterSpacing: '0.2em' } } }}
            data-testid="live-code-input"
          />
          <Button type="submit" variant="contained" size="large" fullWidth disabled={digits.length !== 6} sx={{ mt: 2 }}>
            {t("Continuer")}
          </Button>
        </Box>
      </Paper>
    </LiveShell>
  );
}

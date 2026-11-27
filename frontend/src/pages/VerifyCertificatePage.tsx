import CheckCircle from '@mui/icons-material/CheckCircle';
import ErrorOutline from '@mui/icons-material/ErrorOutlineOutlined';
import { Box, Button, Paper, Stack, TextField, Typography } from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import axios from 'axios';
import { useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { certificateApi } from '../api/certificates';
import { Logo } from '../components/Logo';
import { Loading } from '../components/QueryState';
import { formatDate, formatPercent } from '../lib/format';
import { tokens } from '../theme/theme';

/**
 * Public page opened from the QR code printed on certificates (no account needed):
 * confirms the certificate exists and shows what it attests.
 */
export function VerifyCertificatePage() {
  const { code = '' } = useParams();
  const navigate = useNavigate();
  const [typed, setTyped] = useState('');
  const result = useQuery({
    queryKey: ['verify', code],
    queryFn: () => certificateApi.verify(code),
    enabled: code.length > 0,
    retry: (count, error) => !(axios.isAxiosError(error) && error.response?.status === 404) && count < 1,
  });
  const notFound = axios.isAxiosError(result.error) && result.error.response?.status === 404;

  return (
    <Box component="main" sx={{ minHeight: '100dvh', bgcolor: 'background.default', px: 2, py: { xs: 3, sm: 6 } }}>
      <Box sx={{ maxWidth: 640, mx: 'auto' }}>
        <Box sx={{ mb: 4 }}>
          <Logo />
        </Box>
        <Typography variant="h2" component="h1" sx={{ mb: 1 }}>
          Vérification de certificat
        </Typography>
        <Typography color="text.secondary" sx={{ mb: 3 }}>
          Cette page confirme qu'un certificat a bien été délivré par LearnHub.
        </Typography>

        {result.isLoading && <Loading label="Vérification" />}

        {result.data && (
          <Paper variant="outlined" sx={{ p: { xs: 2.5, sm: 3.5 }, borderColor: tokens.saffron, borderWidth: 2 }} data-testid="certificate-valid">
            <Stack direction="row" spacing={1.5} sx={{ alignItems: 'center', mb: 2 }}>
              <CheckCircle sx={{ color: 'success.main', fontSize: 32 }} />
              <Typography variant="h4" component="p">
                Certificat authentique
              </Typography>
            </Stack>
            <Typography sx={{ mb: 0.5 }}>Délivré à</Typography>
            <Typography variant="h3" component="p" sx={{ mb: 2 }} data-testid="certificate-learner">
              {result.data.learnerName}
            </Typography>
            <Typography sx={{ mb: 0.5 }}>pour avoir terminé la formation</Typography>
            <Typography variant="h4" component="p" sx={{ mb: 3 }}>
              {result.data.courseTitle}
            </Typography>
            <Box component="dl" sx={{ m: 0, display: 'grid', gridTemplateColumns: 'auto 1fr', columnGap: 3, rowGap: 0.5 }}>
              <Typography component="dt" color="text.secondary">
                Date
              </Typography>
              <Typography component="dd" sx={{ m: 0 }}>
                {formatDate(result.data.issuedAt)}
              </Typography>
              <Typography component="dt" color="text.secondary">
                Formateur
              </Typography>
              <Typography component="dd" sx={{ m: 0 }}>
                {result.data.trainerName}
              </Typography>
              {result.data.finalScore !== null && (
                <>
                  <Typography component="dt" color="text.secondary">
                    Score final
                  </Typography>
                  <Typography component="dd" sx={{ m: 0 }}>
                    {formatPercent(result.data.finalScore)}
                  </Typography>
                </>
              )}
              <Typography component="dt" color="text.secondary">
                Code
              </Typography>
              <Typography component="dd" sx={{ m: 0, letterSpacing: '0.04em' }}>
                {result.data.code}
              </Typography>
            </Box>
          </Paper>
        )}

        {(notFound || code.length === 0 || (result.isError && !notFound)) && (
          <Paper variant="outlined" sx={{ p: 3 }} data-testid="certificate-invalid">
            {code.length > 0 && (
              <Stack direction="row" spacing={1.5} sx={{ alignItems: 'center', mb: 1.5 }}>
                <ErrorOutline color="error" sx={{ fontSize: 32 }} />
                <Typography variant="h4" component="p">
                  {notFound ? 'Aucun certificat ne correspond à ce code' : 'La vérification a échoué'}
                </Typography>
              </Stack>
            )}
            <Typography color="text.secondary" sx={{ mb: 2 }}>
              {notFound
                ? 'Vérifiez le code imprimé sous le QR code du certificat, au format LH-2026-XXXXXXXX.'
                : code.length === 0
                  ? 'Saisissez le code imprimé sous le QR code du certificat.'
                  : 'Le service est momentanément indisponible. Réessayez dans quelques instants.'}
            </Typography>
            <Stack
              component="form"
              direction={{ xs: 'column', sm: 'row' }}
              spacing={1.5}
              onSubmit={(event) => {
                event.preventDefault();
                if (typed.trim()) navigate(`/certificates/verify/${typed.trim().toUpperCase()}`);
              }}
            >
              <TextField size="small" label="Code du certificat" value={typed} onChange={(e) => setTyped(e.target.value)} />
              <Button type="submit" variant="contained" sx={{ flexShrink: 0 }}>
                Vérifier
              </Button>
            </Stack>
          </Paper>
        )}
      </Box>
    </Box>
  );
}

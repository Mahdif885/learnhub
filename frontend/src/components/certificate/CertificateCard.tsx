import ContentCopy from '@mui/icons-material/ContentCopy';
import LinkedIn from '@mui/icons-material/LinkedIn';
import ShareOutlined from '@mui/icons-material/ShareOutlined';
import { Box, Button, Link, Paper, Stack, Tooltip, Typography } from '@mui/material';
import { useState } from 'react';
import { Link as RouterLink } from 'react-router-dom';
import { formatDate, formatPercent } from '../../lib/format';
import { linkedInAddToProfileUrl, linkedInShareUrl } from '../../lib/linkedin';
import { tokens } from '../../theme/theme';
import type { Certificate } from '../../types/certificate';
import { DownloadCertificateButton } from './DownloadCertificateButton';

/**
 * A certificate as a small diploma: saffron frame (the achievement color), course title as the headline,
 * the facts printed on the PDF, and the actions.
 */
export function CertificateCard({ certificate }: { certificate: Certificate }) {
  const [copied, setCopied] = useState(false);
  const verifyPath = `/certificates/verify/${certificate.code}`;

  const copy = async () => {
    try {
      await navigator.clipboard.writeText(certificate.verificationUrl);
      setCopied(true);
      setTimeout(() => setCopied(false), 2000);
    } catch {
      /* clipboard refused: the link stays visible below */
    }
  };

  return (
    <Paper
      variant="outlined"
      data-testid="certificate"
      sx={{ p: { xs: 2.5, sm: 3 }, borderColor: tokens.saffron, borderWidth: 2, position: 'relative', overflow: 'hidden' }}
    >
      <Box
        aria-hidden
        sx={{ position: 'absolute', inset: 6, border: 1, borderColor: tokens.saffron, borderRadius: 2, opacity: 0.35, pointerEvents: 'none' }}
      />
      <Typography color="text.secondary">Certificat de réussite</Typography>
      <Typography variant="h3" component="h2" sx={{ mt: 0.5, mb: 1.5 }}>
        {certificate.courseTitle}
      </Typography>
      <Box component="dl" sx={{ m: 0, display: 'grid', gridTemplateColumns: 'auto 1fr', columnGap: 3, rowGap: 0.5, mb: 2.5 }}>
        <Typography component="dt" color="text.secondary">
          Délivré le
        </Typography>
        <Typography component="dd" sx={{ m: 0 }}>
          {formatDate(certificate.issuedAt)}
        </Typography>
        <Typography component="dt" color="text.secondary">
          Formateur
        </Typography>
        <Typography component="dd" sx={{ m: 0 }}>
          {certificate.trainerName}
        </Typography>
        {certificate.finalScore !== null && (
          <>
            <Typography component="dt" color="text.secondary">
              Score final
            </Typography>
            <Typography component="dd" sx={{ m: 0 }}>
              {formatPercent(certificate.finalScore)}
            </Typography>
          </>
        )}
        <Typography component="dt" color="text.secondary">
          Code
        </Typography>
        <Typography component="dd" sx={{ m: 0, letterSpacing: '0.04em' }} data-testid="certificate-code">
          {certificate.code}
        </Typography>
      </Box>
      <Stack direction="row" spacing={1.5} sx={{ flexWrap: 'wrap', rowGap: 1, alignItems: 'center' }}>
        <DownloadCertificateButton certificate={certificate} variant="contained" />
        <Button
          variant="outlined"
          startIcon={<LinkedIn />}
          href={linkedInAddToProfileUrl(certificate)}
          target="_blank"
          rel="noopener noreferrer"
          data-testid="linkedin-add"
        >
          Ajouter à LinkedIn
        </Button>
        <Button
          startIcon={<ShareOutlined />}
          href={linkedInShareUrl(certificate)}
          target="_blank"
          rel="noopener noreferrer"
          aria-label="Partager sur LinkedIn (nouvel onglet)"
        >
          Partager
        </Button>
        <Tooltip title={copied ? 'Lien copié' : 'Copier le lien public de vérification'}>
          <Button startIcon={<ContentCopy />} onClick={copy}>
            {copied ? 'Lien copié' : 'Copier le lien de vérification'}
          </Button>
        </Tooltip>
        <Link component={RouterLink} to={verifyPath} data-testid="verify-link">
          Voir la page de vérification
        </Link>
      </Stack>
    </Paper>
  );
}

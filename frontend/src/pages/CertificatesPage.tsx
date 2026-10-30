import { Box, Button, Stack, Typography } from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import { Link as RouterLink } from 'react-router-dom';
import { certificateApi } from '../api/certificates';
import { CertificateCard } from '../components/certificate/CertificateCard';
import { ErrorState, Loading } from '../components/QueryState';

/** The learner's certificates, newest first. */
export function CertificatesPage() {
  const certificates = useQuery({ queryKey: ['certificates'], queryFn: certificateApi.mine });

  return (
    <Box sx={{ maxWidth: 820 }}>
      <Typography variant="h2" component="h1" sx={{ mb: 1 }}>
        Mes certificats
      </Typography>
      <Typography color="text.secondary" sx={{ mb: 4, maxWidth: 640 }}>
        Un certificat est délivré pour chaque cours terminé à 100 %. Son code et son QR code permettent à n'importe qui
        de vérifier qu'il est authentique.
      </Typography>

      {certificates.isLoading && <Loading />}
      {certificates.isError && <ErrorState error={certificates.error} onRetry={() => certificates.refetch()} />}

      {certificates.data?.length === 0 && (
        <Stack spacing={2} sx={{ alignItems: 'flex-start' }}>
          <Typography variant="h4" component="p">
            Pas encore de certificat
          </Typography>
          <Typography color="text.secondary">
            Terminez toutes les leçons d'un cours et réussissez ses quiz pour obtenir votre premier certificat.
          </Typography>
          <Button variant="contained" component={RouterLink} to="/my-courses">
            Voir mes cours
          </Button>
        </Stack>
      )}

      <Stack spacing={3}>
        {certificates.data?.map((certificate) => <CertificateCard key={certificate.code} certificate={certificate} />)}
      </Stack>
    </Box>
  );
}

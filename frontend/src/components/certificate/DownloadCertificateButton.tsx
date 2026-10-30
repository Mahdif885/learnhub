import DownloadOutlined from '@mui/icons-material/DownloadOutlined';
import { Button, type ButtonProps } from '@mui/material';
import { useState } from 'react';
import { parseApiError } from '../../api/client';
import { certificateApi } from '../../api/certificates';
import type { Certificate } from '../../types/certificate';

/** Downloads a certificate PDF; reports a failure inline on the button's title. */
export function DownloadCertificateButton({
  certificate,
  label = 'Télécharger le certificat',
  ...props
}: { certificate: Certificate; label?: string } & Omit<ButtonProps, 'onClick'>) {
  const [pending, setPending] = useState(false);
  const [error, setError] = useState<string | null>(null);
  return (
    <Button
      startIcon={<DownloadOutlined />}
      disabled={pending}
      title={error ?? undefined}
      color={error ? 'error' : props.color}
      data-testid="download-certificate"
      {...props}
      onClick={async () => {
        setPending(true);
        setError(null);
        try {
          await certificateApi.download(certificate);
        } catch (e) {
          setError(parseApiError(e).message);
        } finally {
          setPending(false);
        }
      }}
    >
      {pending ? 'Préparation du PDF…' : error ? 'Échec, réessayer' : label}
    </Button>
  );
}

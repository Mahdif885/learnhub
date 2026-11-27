import { api } from './client';
import type { Certificate, CertificateVerification } from '../types/certificate';

export const certificateApi = {
  mine: () => api.get<Certificate[]>('/me/certificates').then((r) => r.data),
  verify: (code: string) =>
    api.get<CertificateVerification>(`/certificates/verify/${encodeURIComponent(code)}`).then((r) => r.data),

  /** Downloads the PDF with the JWT, then hands it to the browser as a file. */
  download: async (certificate: Certificate) => {
    const response = await api.get<Blob>(certificate.pdfUrl, { responseType: 'blob', timeout: 60_000 });
    const url = URL.createObjectURL(response.data);
    const link = document.createElement('a');
    link.href = url;
    link.download = `certificat-${certificate.code}.pdf`;
    document.body.appendChild(link);
    link.click();
    link.remove();
    setTimeout(() => URL.revokeObjectURL(url), 10_000);
  },
};

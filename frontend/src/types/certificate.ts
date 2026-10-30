export interface Certificate {
  code: string;
  courseId: number;
  courseTitle: string;
  courseSlug: string;
  trainerName: string;
  issuedAt: string;
  finalScore: number | null;
  /** Relative to the API base; needs the Authorization header. */
  pdfUrl: string;
  /** Public page behind the QR code. */
  verificationUrl: string;
}

export interface CertificateVerification {
  code: string;
  learnerName: string;
  courseTitle: string;
  trainerName: string;
  issuedAt: string;
  finalScore: number | null;
}

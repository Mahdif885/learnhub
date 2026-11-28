import type { Certificate } from '../types/certificate';

/**
 * LinkedIn "Add to profile" link: opens the learner's profile with the certification form pre-filled
 * (name, issuer, date, credential id and verification URL). LearnHub has no LinkedIn company page,
 * so the issuer is given by name (organizationName) rather than by id.
 */
export function linkedInAddToProfileUrl(certificate: Certificate): string {
  const issued = new Date(certificate.issuedAt);
  const params = new URLSearchParams({
    startTask: 'CERTIFICATION_NAME',
    name: certificate.courseTitle,
    organizationName: 'LearnHub',
    issueYear: String(issued.getFullYear()),
    issueMonth: String(issued.getMonth() + 1),
    certUrl: certificate.verificationUrl,
    certId: certificate.code,
  });
  return `https://www.linkedin.com/profile/add?${params.toString()}`;
}

/** LinkedIn share dialog for the public verification page of a certificate. */
export function linkedInShareUrl(certificate: Certificate): string {
  return `https://www.linkedin.com/sharing/share-offsite/?url=${encodeURIComponent(certificate.verificationUrl)}`;
}

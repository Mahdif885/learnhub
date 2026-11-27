package com.learnhub.certificate;

import java.time.Instant;

/**
 * Everything printed on a certificate.
 *
 * @param finalScore     percentage, or null to hide the score line
 * @param programSummary what the course covered, e.g. "2 modules, 5 leçons et 1 quiz" (null to hide)
 */
public record CertificateData(
        String code,
        String learnerName,
        String courseTitle,
        String trainerName,
        Instant issuedAt,
        Double finalScore,
        String programSummary,
        String verificationUrl
) {}

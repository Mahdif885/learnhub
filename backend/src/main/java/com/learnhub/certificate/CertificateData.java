package com.learnhub.certificate;

import java.time.Instant;

/**
 * Everything printed on a certificate.
 *
 * @param finalScore percentage, or null to hide the score line
 */
public record CertificateData(
        String code,
        String learnerName,
        String courseTitle,
        String trainerName,
        Instant issuedAt,
        Double finalScore,
        String verificationUrl
) {}

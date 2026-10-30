package com.learnhub.dto.certificate;

import java.time.Instant;

/** Public answer to "is this certificate genuine?": only what is printed on the certificate. */
public record CertificateVerificationDto(
        String code,
        String learnerName,
        String courseTitle,
        String trainerName,
        Instant issuedAt,
        Double finalScore
) {}

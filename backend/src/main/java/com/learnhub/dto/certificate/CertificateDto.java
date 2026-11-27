package com.learnhub.dto.certificate;

import java.time.Instant;

/**
 * A certificate owned by the learner.
 *
 * @param pdfUrl          relative to the API base: GET it with the Authorization header
 * @param verificationUrl public page printed in the QR code
 */
public record CertificateDto(
        String code,
        Long courseId,
        String courseTitle,
        String courseSlug,
        String trainerName,
        Instant issuedAt,
        Double finalScore,
        String pdfUrl,
        String verificationUrl
) {}

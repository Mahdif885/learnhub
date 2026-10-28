package com.learnhub.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Completion certificate. The PDF is generated with PDFBox and stored in MinIO;
 * {@link #code} is printed on it (and in its QR code) for public verification.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "certificates")
public class Certificate extends BaseEntity {

    @Column(nullable = false, unique = true, length = 32)
    private String code;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "enrollment_id", nullable = false, unique = true)
    private Enrollment enrollment;

    @Column(nullable = false)
    private Instant issuedAt;

    /** Average quiz percentage at completion time, printed on the certificate. */
    private Double finalScore;

    /** MinIO key of the generated PDF. */
    private String objectKey;
}

package com.learnhub.service;

import com.learnhub.certificate.CertificateData;
import com.learnhub.certificate.CertificatePdfGenerator;
import com.learnhub.config.AppProperties;
import com.learnhub.domain.Certificate;
import com.learnhub.domain.Course;
import com.learnhub.domain.Enrollment;
import com.learnhub.domain.EnrollmentStatus;
import com.learnhub.domain.Role;
import com.learnhub.dto.NotificationMessage;
import com.learnhub.dto.certificate.CertificateDto;
import com.learnhub.dto.certificate.CertificateVerificationDto;
import com.learnhub.exception.ApiException;
import com.learnhub.repository.CertificateRepository;
import com.learnhub.repository.EnrollmentRepository;
import com.learnhub.repository.QuizAttemptRepository;
import com.learnhub.security.AppUserPrincipal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.Year;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Completion certificates.
 *
 * <ul>
 *   <li>Issued once per enrollment, when the course reaches 100 % ({@link ProgressService}).</li>
 *   <li>The PDF is generated with PDFBox on first download and kept in MinIO; if storage is
 *       unavailable it is generated on the fly, so a download never fails because of MinIO.</li>
 *   <li>Anyone can check a certificate by its code (public page reached from the QR code).</li>
 * </ul>
 */
@Service
@Transactional
public class CertificateService {

    private static final Logger log = LoggerFactory.getLogger(CertificateService.class);
    /** No 0/O or 1/I: codes are read and typed by people. */
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();
    /** Bump when the PDF design changes, so stored certificates are regenerated on next download. */
    static final String TEMPLATE_VERSION = "design2";

    private final CertificateRepository certificates;
    private final EnrollmentRepository enrollments;
    private final QuizAttemptRepository quizAttempts;
    private final CertificatePdfGenerator generator;
    private final StorageService storage;
    private final RealtimeNotifier notifier;
    private final String verificationBaseUrl;

    public CertificateService(CertificateRepository certificates, EnrollmentRepository enrollments,
                              QuizAttemptRepository quizAttempts, CertificatePdfGenerator generator, StorageService storage,
                              RealtimeNotifier notifier, AppProperties properties) {
        this.certificates = certificates;
        this.enrollments = enrollments;
        this.quizAttempts = quizAttempts;
        this.generator = generator;
        this.storage = storage;
        this.notifier = notifier;
        this.verificationBaseUrl = properties.certificates().verificationBaseUrl().replaceAll("/+$", "");
    }

    /** Creates the certificate of a completed enrollment (idempotent). */
    public Certificate issue(Enrollment enrollment) {
        if (enrollment.getStatus() != EnrollmentStatus.COMPLETED) {
            throw new IllegalStateException("Enrollment " + enrollment.getId() + " is not completed");
        }
        return certificates.findByEnrollmentId(enrollment.getId()).orElseGet(() -> {
            Certificate certificate = new Certificate();
            certificate.setEnrollment(enrollment);
            certificate.setCode(newCode());
            certificate.setIssuedAt(enrollment.getCompletedAt() != null ? enrollment.getCompletedAt() : Instant.now());
            certificate.setFinalScore(finalScore(enrollment));
            certificates.save(certificate);
            notifyIssued(certificate);
            return certificate;
        });
    }

    /** My certificates. Also issues missing ones for courses completed before certificates existed. */
    public List<CertificateDto> mine(AppUserPrincipal user) {
        enrollments.findByUserIdAndStatus(user.id(), EnrollmentStatus.COMPLETED).forEach(this::issue);
        return certificates.findByEnrollmentUserIdOrderByIssuedAtDesc(user.id()).stream().map(this::toDto).toList();
    }

    /** The PDF, for its owner, the course trainer and administrators. */
    public Pdf pdf(String code, AppUserPrincipal user) {
        Certificate certificate = certificates.findByCode(normalize(code))
                .orElseThrow(() -> ApiException.notFound("Certificat introuvable"));
        Enrollment enrollment = certificate.getEnrollment();
        boolean owner = enrollment.getUser().getId().equals(user.id());
        boolean trainer = enrollment.getCourse().getTrainer().getId().equals(user.id());
        if (!owner && !trainer && user.role() != Role.ADMIN) {
            throw ApiException.notFound("Certificat introuvable");
        }
        String fileName = "certificat-" + certificate.getCode() + ".pdf";

        // A PDF stored with an older design is generated again with the current one.
        if (certificate.getObjectKey() != null && certificate.getObjectKey().contains(TEMPLATE_VERSION)) {
            try (InputStream in = storage.download(certificate.getObjectKey())) {
                return new Pdf(fileName, in.readAllBytes());
            } catch (IOException | StorageService.StorageException e) {
                log.warn("Stored certificate {} unreadable, generating it again: {}", certificate.getCode(), e.getMessage());
            }
        }
        byte[] bytes = generator.generate(data(certificate));
        try {
            certificate.setObjectKey(storage.upload("certificates", TEMPLATE_VERSION + "-" + fileName, new ByteArrayInputStream(bytes),
                    bytes.length, "application/pdf"));
        } catch (StorageService.StorageException e) {
            log.warn("Certificate {} served without being stored: {}", certificate.getCode(), e.getMessage());
        }
        return new Pdf(fileName, bytes);
    }

    /** Public check of a certificate code. */
    @Transactional(readOnly = true)
    public CertificateVerificationDto verify(String code) {
        Certificate c = certificates.findByCode(normalize(code))
                .orElseThrow(() -> ApiException.notFound("Aucun certificat ne correspond à ce code"));
        Enrollment e = c.getEnrollment();
        Course course = e.getCourse();
        return new CertificateVerificationDto(c.getCode(), e.getUser().getFullName(), course.getTitle(),
                course.getTrainer().getFullName(), c.getIssuedAt(), c.getFinalScore());
    }

    public record Pdf(String fileName, byte[] bytes) {}

    // ---------------------------------------------------------------- helpers

    private CertificateDto toDto(Certificate c) {
        Course course = c.getEnrollment().getCourse();
        return new CertificateDto(c.getCode(), course.getId(), course.getTitle(), course.getSlug(),
                course.getTrainer().getFullName(), c.getIssuedAt(), c.getFinalScore(),
                "/certificates/" + c.getCode() + "/pdf", verificationUrl(c.getCode()));
    }

    private CertificateData data(Certificate c) {
        Enrollment e = c.getEnrollment();
        Course course = e.getCourse();
        return new CertificateData(c.getCode(), e.getUser().getFullName(), course.getTitle(),
                course.getTrainer().getFullName(), c.getIssuedAt(), c.getFinalScore(), programSummary(course),
                verificationUrl(c.getCode()));
    }

    /** "2 modules, 5 leçons et 1 quiz", printed under the course title. */
    static String programSummary(Course course) {
        int modules = course.getModules().size();
        int lessons = course.getModules().stream().mapToInt(m -> m.getLessons().size()).sum();
        int quizzes = course.getModules().stream().mapToInt(m -> m.getQuizzes().size()).sum();
        if (lessons == 0) {
            return null;
        }
        String text = plural(modules, "module") + ", " + plural(lessons, "leçon");
        return quizzes == 0 ? text.replace(", ", " et ") : text + " et " + plural(quizzes, "quiz");
    }

    private static String plural(int count, String word) {
        return count + " " + (count > 1 && !word.endsWith("z") ? word + "s" : word);
    }

    private String verificationUrl(String code) {
        return verificationBaseUrl + "/" + code;
    }

    /** Average of the best score obtained at each quiz of the course; null for a course without quiz. */
    private Double finalScore(Enrollment enrollment) {
        List<Object[]> rows = quizAttempts.bestPercentages(enrollment.getUser().getId(), enrollment.getCourse().getId());
        if (rows.isEmpty()) {
            return null;
        }
        double average = rows.stream().mapToDouble(r -> ((Number) r[1]).doubleValue()).average().orElse(0);
        return Math.round(average * 10) / 10.0;
    }

    /** LH-2026-7KQ2MX9A */
    private String newCode() {
        String code;
        do {
            StringBuilder sb = new StringBuilder("LH-").append(Year.now().getValue()).append('-');
            for (int i = 0; i < 8; i++) {
                sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
            }
            code = sb.toString();
        } while (certificates.existsByCode(code));
        return code;
    }

    private static String normalize(String code) {
        return code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
    }

    private void notifyIssued(Certificate certificate) {
        Enrollment e = certificate.getEnrollment();
        String learnerEmail = e.getUser().getEmail();
        var message = NotificationMessage.of("CERTIFICATE_ISSUED", "Certificat disponible",
                "Votre certificat pour « " + e.getCourse().getTitle() + " » est prêt à télécharger",
                Map.of("courseId", e.getCourse().getId(), "code", certificate.getCode()));
        AfterCommit.run(() -> notifier.notifyUser(learnerEmail, message));
    }
}

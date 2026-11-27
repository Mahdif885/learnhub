package com.learnhub.dto.dashboard;

import com.learnhub.dto.certificate.CertificateDto;
import com.learnhub.dto.course.EnrollmentDto;

import java.time.Instant;
import java.util.List;

/**
 * Learner home page.
 *
 * @param resume the course to resume: the most recently opened one not finished, null if none
 */
public record LearnerDashboardDto(
        EnrollmentDto resume,
        Stats stats,
        List<EnrollmentDto> inProgress,
        List<RecentAttempt> recentAttempts,
        List<CertificateDto> certificates
) {
    /** @param averageQuizScore average of the best score at each quiz taken, null before the first quiz */
    public record Stats(int activeCourses, int completedCourses, int certificates, long lessonsCompleted,
                        long timeSpentSeconds, Double averageQuizScore) {}

    public record RecentAttempt(Long quizId, String quizTitle, String courseTitle, String courseSlug,
                                Double percentage, Boolean passed, Instant submittedAt) {}
}

package com.learnhub.dto.dashboard;

import com.learnhub.domain.EnrollmentStatus;

import java.time.Instant;

/** One learner of a course, as listed in the trainer's "Apprenants" tab. */
public record CourseLearnerDto(
        Long learnerId,
        String name,
        String email,
        Instant enrolledAt,
        Instant lastAccessedAt,
        EnrollmentStatus status,
        double progressPercent,
        int completedLessons,
        int totalLessons,
        int passedQuizzes,
        int totalQuizzes,
        long timeSpentSeconds,
        Double averageQuizScore,
        String certificateCode
) {}

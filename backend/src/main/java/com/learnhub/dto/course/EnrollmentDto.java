package com.learnhub.dto.course;

import com.learnhub.domain.EnrollmentStatus;

import java.time.Instant;

public record EnrollmentDto(
        Long id,
        CourseSummaryDto course,
        EnrollmentStatus status,
        double progressPercent,
        Instant enrolledAt,
        Instant lastAccessedAt,
        Instant completedAt
) {}

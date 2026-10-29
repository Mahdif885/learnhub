package com.learnhub.dto.course;

import com.learnhub.domain.EnrollmentStatus;

import java.time.Instant;
import java.util.List;

/**
 * A learner's progress in a course. Items are the lessons (completed) and the quizzes (passed).
 *
 * @param resumeLessonId lesson to open with "Continuer": the last one opened, else the first not completed
 */
public record CourseProgressDto(
        double percent,
        EnrollmentStatus status,
        int completedItems,
        int totalItems,
        List<Long> completedLessonIds,
        List<Long> passedQuizIds,
        Long resumeLessonId,
        Instant completedAt
) {}

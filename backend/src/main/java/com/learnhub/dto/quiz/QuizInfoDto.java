package com.learnhub.dto.quiz;

import java.util.List;

/**
 * Quiz home page for a learner: rules, previous attempts and whether a new attempt can start.
 *
 * @param attemptsLeft        null when attempts are unlimited
 * @param inProgressAttemptId attempt to resume, if any
 * @param blockedReason       why {@code canStart} is false, in plain words
 */
public record QuizInfoDto(
        Long id,
        String title,
        String description,
        Long courseId,
        String courseSlug,
        String courseTitle,
        String moduleTitle,
        int questionCount,
        double totalPoints,
        Integer timeLimitSeconds,
        Integer maxAttempts,
        int passingScore,
        int attemptsUsed,
        Integer attemptsLeft,
        Double bestPercentage,
        boolean passed,
        Long inProgressAttemptId,
        boolean canStart,
        String blockedReason,
        List<AttemptSummaryDto> attempts
) {}

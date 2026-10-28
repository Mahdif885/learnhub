package com.learnhub.dto.quiz;

import java.util.List;

/**
 * Results of a quiz for its trainer.
 *
 * @param averagePercentage average of graded attempts, null when none
 * @param passRate          share of learners who passed at least once (0 to 100), null when none
 */
public record QuizResultsDto(
        Long quizId,
        String title,
        Long courseId,
        String courseTitle,
        int passingScore,
        int attemptCount,
        int learnerCount,
        Double averagePercentage,
        Double passRate,
        List<QuestionStat> questions,
        List<LearnerAttempt> attempts
) {
    /** @param successRate share of graded answers that were correct (0 to 100), null when none */
    public record QuestionStat(Long questionId, String text, Double successRate) {}

    public record LearnerAttempt(String learnerName, String learnerEmail, AttemptSummaryDto attempt) {}
}

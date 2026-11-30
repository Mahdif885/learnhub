package com.learnhub.dto.quiz;

import com.learnhub.domain.QuestionType;

import java.util.List;

/**
 * Results of a quiz for its trainer.
 *
 * @param averagePercentage average of graded attempts, null when none
 * @param passRate          share of learners who passed at least once (0 to 100), null when none
 * @param analysisFrom      graded attempts needed before the discrimination index and the alerts are computed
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
        int analysisFrom,
        List<QuestionStat> questions,
        List<LearnerAttempt> attempts
) {
    /**
     * @param successRate    share of graded answers that were correct (0 to 100), null when none
     * @param answers        graded attempts that answered this question
     * @param choices        how often each answer was chosen, in the question's order
     * @param discrimination share of correct answers in the best half of the attempts minus the other half
     *                       (-1 to 1); null under 6 graded attempts
     * @param alerts         TOO_EASY, TOO_HARD, STRONG_DISTRACTOR, NOT_DISCRIMINATING; empty under 6 graded attempts
     */
    public record QuestionStat(Long questionId, String text, Double successRate, QuestionType type, int answers,
                               List<ChoiceStat> choices, Double discrimination, List<String> alerts) {}

    /** @param share part of the answers to the question that include this choice (0 to 100) */
    public record ChoiceStat(Long choiceId, String text, boolean correct, int picked, double share) {}

    public record LearnerAttempt(String learnerName, String learnerEmail, AttemptSummaryDto attempt) {}
}

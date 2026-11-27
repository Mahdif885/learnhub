package com.learnhub.dto.quiz;

import com.learnhub.domain.QuestionType;

import java.time.Instant;
import java.util.List;

/**
 * An attempt being taken: questions without the correct answers.
 *
 * @param deadline   null without time limit
 * @param serverTime lets the browser correct its clock for the countdown
 */
public record AttemptDto(
        Long id,
        Long quizId,
        String quizTitle,
        int attemptNumber,
        Instant startedAt,
        Instant deadline,
        Instant serverTime,
        List<Question> questions
) {
    public record Question(Long id, String text, QuestionType type, double points, List<Choice> choices) {}

    public record Choice(Long id, String text) {}
}

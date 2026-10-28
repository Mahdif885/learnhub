package com.learnhub.dto.quiz;

import com.learnhub.domain.QuestionType;

import java.util.List;

/**
 * Graded attempt.
 *
 * @param showCorrection when false, {@code correctChoiceIds} and {@code explanation} are null
 */
public record AttemptResultDto(
        AttemptSummaryDto attempt,
        Long quizId,
        String quizTitle,
        String courseSlug,
        int passingScore,
        boolean showCorrection,
        List<QuestionResult> questions
) {
    public record QuestionResult(
            Long id,
            String text,
            QuestionType type,
            double points,
            double earnedPoints,
            boolean correct,
            List<Long> selectedChoiceIds,
            List<Long> correctChoiceIds,
            String explanation,
            List<AttemptDto.Choice> choices
    ) {}
}

package com.learnhub.dto.quiz;

import com.learnhub.domain.QuestionType;

import java.util.List;

/**
 * Quiz as seen by its trainer, correct answers included.
 *
 * @param hasAttempts when true, questions can no longer be changed (only the settings)
 */
public record QuizEditorDto(
        Long id,
        Long moduleId,
        String moduleTitle,
        Long courseId,
        String courseTitle,
        String courseSlug,
        String title,
        String description,
        Integer timeLimitSeconds,
        Integer maxAttempts,
        int passingScore,
        boolean shuffleQuestions,
        boolean showCorrection,
        boolean hasAttempts,
        List<Question> questions
) {
    public record Question(Long id, String text, QuestionType type, double points, String explanation, List<Choice> choices) {}

    public record Choice(Long id, String text, boolean correct) {}
}

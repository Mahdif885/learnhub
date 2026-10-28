package com.learnhub.dto.quiz;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Whole quiz, saved at once by the editor.
 *
 * @param timeLimitSeconds null for no time limit
 * @param maxAttempts      null for unlimited attempts
 */
public record QuizRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 1000) String description,
        @Min(30) @Max(14400) Integer timeLimitSeconds,
        @Min(1) @Max(100) Integer maxAttempts,
        @Min(0) @Max(100) int passingScore,
        boolean shuffleQuestions,
        boolean showCorrection,
        @NotNull @Size(min = 1, max = 100, message = "doit contenir entre 1 et 100 questions") List<@Valid QuestionRequest> questions
) {}

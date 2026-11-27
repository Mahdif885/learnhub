package com.learnhub.dto.quiz;

import com.learnhub.domain.QuestionType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * A question and its choices. Rules on correct answers per type are checked in QuizAuthoringService:
 * SINGLE_CHOICE exactly one, MULTIPLE_CHOICE at least one, TRUE_FALSE two choices with one correct.
 *
 * @param id null for a new question; the existing id to edit it in place
 */
public record QuestionRequest(
        Long id,
        @NotBlank @Size(max = 2000) String text,
        @NotNull QuestionType type,
        @DecimalMin(value = "0.5") @DecimalMax(value = "100") double points,
        @Size(max = 2000) String explanation,
        @NotNull @Size(min = 2, max = 10, message = "doit contenir entre 2 et 10 réponses") List<@Valid ChoiceRequest> choices
) {}

package com.learnhub.dto.quiz;

import java.util.List;

/**
 * Draft questions for the trainer to review: nothing is saved until the quiz is.
 *
 * @param rejected proposals dropped because they were incomplete, duplicated or of another type
 * @param model    the model that wrote them
 */
public record GeneratedQuestionsDto(List<QuestionRequest> questions, int rejected, String model) {
}

package com.learnhub.dto.tutor;

import jakarta.validation.constraints.NotBlank;

/**
 * @param question the learner's question (length checked against {@code app.tutor.max-question-length})
 * @param lessonId lesson open in the player, if any: the tutor focuses on it
 */
public record TutorQuestionRequest(@NotBlank String question, Long lessonId) {}

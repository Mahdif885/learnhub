package com.learnhub.dto.quiz;

import com.learnhub.domain.QuestionType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Ask the AI for draft questions on a module's lessons.
 *
 * @param count  questions wanted, 1 to 10
 * @param types  allowed types; empty or null for all
 * @param avoid  texts of questions already in the quiz, not to be proposed again
 * @param focus  optional instruction from the trainer ("insister sur les jointures")
 */
public record GenerateQuestionsRequest(@Min(1) @Max(10) int count, List<QuestionType> types,
                                       @Size(max = 100) List<@Size(max = 2000) String> avoid,
                                       @Size(max = 300) String focus) {
}

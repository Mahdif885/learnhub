package com.learnhub.dto.study;

import java.time.Instant;
import java.util.List;

/**
 * Revision material of a lesson. {@code available} is false until someone generates it;
 * {@code stale} is true when the lesson changed since, and {@code canGenerate} when the AI model is on.
 */
public record StudyAidDto(Long lessonId, boolean available, boolean stale, boolean canGenerate, String summary,
                          List<String> keyPoints, List<Flashcard> flashcards, String model, Instant generatedAt) {

    public record Flashcard(String question, String answer) {}

    public static StudyAidDto none(Long lessonId, boolean canGenerate) {
        return new StudyAidDto(lessonId, false, false, canGenerate, null, List.of(), List.of(), null, null);
    }
}

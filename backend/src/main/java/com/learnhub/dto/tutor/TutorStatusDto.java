package com.learnhub.dto.tutor;

/**
 * @param enabled           false when the tutor is off or its model cannot answer now: the interface hides it
 * @param provider          "ollama" (local model) or "claude"
 * @param model             model answering
 * @param maxQuestionLength longest question accepted, in characters
 */
public record TutorStatusDto(boolean enabled, String provider, String model, int maxQuestionLength) {}

package com.learnhub.dto.quiz;

import jakarta.validation.constraints.NotNull;

import java.util.List;

public record AnswerRequest(@NotNull Long questionId, @NotNull List<Long> choiceIds) {}

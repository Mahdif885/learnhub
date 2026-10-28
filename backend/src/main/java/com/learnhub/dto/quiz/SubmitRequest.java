package com.learnhub.dto.quiz;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/** Answers of an attempt. Unanswered questions may be omitted: they score 0. */
public record SubmitRequest(@NotNull List<@Valid AnswerRequest> answers) {}

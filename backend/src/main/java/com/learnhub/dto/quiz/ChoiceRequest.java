package com.learnhub.dto.quiz;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** @param id null for a new choice; the existing id to edit it in place */
public record ChoiceRequest(Long id, @NotBlank @Size(max = 1000) String text, boolean correct) {}

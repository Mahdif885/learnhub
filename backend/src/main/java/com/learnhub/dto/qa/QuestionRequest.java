package com.learnhub.dto.qa;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record QuestionRequest(@NotBlank @Size(max = 200) String title, @NotBlank @Size(max = 4000) String body) {
}

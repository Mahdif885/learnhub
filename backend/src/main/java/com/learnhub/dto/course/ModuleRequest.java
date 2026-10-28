package com.learnhub.dto.course;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ModuleRequest(@NotBlank @Size(max = 200) String title, @Size(max = 1000) String description) {}

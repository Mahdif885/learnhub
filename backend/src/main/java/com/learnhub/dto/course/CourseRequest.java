package com.learnhub.dto.course;

import com.learnhub.domain.CourseLevel;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Create or update the general information of a course. */
public record CourseRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 500) String shortDescription,
        @Size(max = 20000) String description,
        @NotNull CourseLevel level,
        @Pattern(regexp = "^[a-z]{2}$", message = "doit être un code de langue à deux lettres (fr, en, ar...)") String language,
        Long categoryId,
        @Min(1) @Max(10000) Integer estimatedDurationMinutes,
        Long thumbnailId
) {}

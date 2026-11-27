package com.learnhub.dto.course;

import com.learnhub.domain.CourseLevel;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Create or update the general information of a course.
 * {@code objectives}, {@code skills} and {@code priceCents} left out (null) keep their current value; a price of 0 makes the course free.
 */
public record CourseRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 500) String shortDescription,
        @Size(max = 20000) String description,
        @NotNull CourseLevel level,
        @Pattern(regexp = "^[a-z]{2}$", message = "doit être un code de langue à deux lettres (fr, en, ar...)") String language,
        Long categoryId,
        @Min(1) @Max(10000) Integer estimatedDurationMinutes,
        Long thumbnailId,
        @Size(max = 8, message = "8 objectifs au maximum") List<@Size(max = 200) String> objectives,
        @Size(max = 12, message = "12 compétences au maximum") List<@Size(max = 40) String> skills,
        @Min(value = 0) @Max(value = 100000, message = "1 000 au maximum") Integer priceCents
) {}

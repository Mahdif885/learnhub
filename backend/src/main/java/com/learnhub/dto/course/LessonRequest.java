package com.learnhub.dto.course;

import com.learnhub.domain.LessonType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Create or update a lesson. VIDEO and DOCUMENT lessons need a {@code mediaId} returned by POST /media;
 * TEXT lessons need {@code content}. These rules are checked in CourseAuthoringService.
 */
public record LessonRequest(
        @NotBlank @Size(max = 200) String title,
        @NotNull LessonType type,
        @Size(max = 100000) String content,
        @Min(0) @Max(86400) Integer durationSeconds,
        boolean preview,
        Long mediaId
) {}

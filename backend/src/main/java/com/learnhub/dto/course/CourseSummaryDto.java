package com.learnhub.dto.course;

import com.learnhub.domain.CourseLevel;
import com.learnhub.domain.CourseStatus;

import java.time.Instant;

/**
 * Course card shown in the catalog and in the trainer's list.
 *
 * @param thumbnailUrl relative to the API base (/api), or null when the course has no image
 * @param totalDurationSeconds sum of lesson durations
 */
public record CourseSummaryDto(
        Long id,
        String title,
        String slug,
        String shortDescription,
        CourseLevel level,
        CourseStatus status,
        String language,
        Integer estimatedDurationMinutes,
        CategoryDto category,
        TrainerDto trainer,
        String thumbnailUrl,
        int moduleCount,
        int lessonCount,
        int totalDurationSeconds,
        long enrollmentCount,
        Instant publishedAt,
        Instant updatedAt,
        Double ratingAverage,
        long ratingCount,
        Integer priceCents
) {}

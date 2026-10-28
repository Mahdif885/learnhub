package com.learnhub.dto.course;

import com.learnhub.domain.LessonType;

/** Lesson as listed in a course outline: no content, which is only served to allowed users. */
public record LessonSummaryDto(Long id, String title, LessonType type, int position, Integer durationSeconds,
                               boolean preview, boolean hasMedia) {}

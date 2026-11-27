package com.learnhub.dto.course;

/** Where the learner is in one lesson. */
public record LessonProgressDto(Long lessonId, boolean completed, int lastPositionSeconds, int timeSpentSeconds) {}

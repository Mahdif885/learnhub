package com.learnhub.dto.course;

/** Answer to a progress update: the lesson and the whole course, so the page can refresh both. */
public record ProgressUpdateDto(LessonProgressDto lesson, CourseProgressDto course) {}

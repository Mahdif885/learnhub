package com.learnhub.dto.course;

import com.learnhub.domain.LessonType;
import com.learnhub.dto.MediaFileDto;

/**
 * A lesson with its content, served only to users allowed to follow it.
 *
 * @param media the video or document, null for TEXT lessons
 * @param progress the learner's progress in this lesson, null when not enrolled
 */
public record LessonDto(
        Long id,
        String title,
        LessonType type,
        String content,
        Integer durationSeconds,
        boolean preview,
        int position,
        Long moduleId,
        Long courseId,
        String courseSlug,
        MediaFileDto media,
        LessonProgressDto progress
) {}

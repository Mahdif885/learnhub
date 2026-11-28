package com.learnhub.dto.qa;

import java.time.Instant;

/**
 * A question in the trainer's inbox.
 *
 * @param answered the course trainer or an administrator answered, or an answer was accepted
 */
public record InboxItemDto(Long questionId, String title, String body, String authorName, Instant createdAt,
                           Long courseId, String courseTitle, String courseSlug, Long lessonId, String lessonTitle,
                           int answerCount, boolean answered) {
}

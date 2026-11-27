package com.learnhub.dto.qa;

import java.time.Instant;

/**
 * @param accepted  marked as the solution
 * @param canDelete the current user wrote it, or moderates the course
 */
public record AnswerDto(Long id, String body, AuthorDto author, Instant createdAt, boolean accepted, boolean mine,
                        boolean canDelete) {
}

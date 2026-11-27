package com.learnhub.dto.qa;

import java.time.Instant;
import java.util.List;

/**
 * A lesson question with its answers, oldest answer first.
 *
 * @param votes     users who have the same question
 * @param voted     the current user voted
 * @param resolved  an answer was accepted
 * @param answeredByTrainer the course trainer (or an administrator) answered
 * @param canAccept the current user may mark the solution: the author or a course editor
 */
public record QuestionDto(Long id, Long lessonId, String title, String body, AuthorDto author, Instant createdAt,
                          long votes, boolean voted, boolean mine, boolean canDelete, boolean canAccept,
                          boolean resolved, boolean answeredByTrainer, List<AnswerDto> answers) {
}

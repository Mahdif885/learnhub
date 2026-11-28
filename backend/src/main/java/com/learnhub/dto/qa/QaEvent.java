package com.learnhub.dto.qa;

/**
 * Pushed on {@code /topic/lessons/{lessonId}/questions} when the questions of a lesson change. It only says
 * what changed: clients reload the list through the API, which applies the access rules and per-user fields.
 *
 * @param type QUESTION_CREATED, QUESTION_DELETED, ANSWER_CREATED, ANSWER_DELETED, ACCEPTED, VOTED
 */
public record QaEvent(String type, Long lessonId, Long questionId) {
}

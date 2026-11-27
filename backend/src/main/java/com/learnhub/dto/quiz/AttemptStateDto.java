package com.learnhub.dto.quiz;

import com.learnhub.domain.AttemptStatus;

/**
 * An attempt as returned by GET /attempts/{id}: exactly one of the two parts is set,
 * {@code inProgress} while it runs, {@code result} once graded or expired.
 */
public record AttemptStateDto(AttemptStatus status, AttemptDto inProgress, AttemptResultDto result) {

    public static AttemptStateDto running(AttemptDto attempt) {
        return new AttemptStateDto(AttemptStatus.IN_PROGRESS, attempt, null);
    }

    public static AttemptStateDto finished(AttemptResultDto result) {
        return new AttemptStateDto(result.attempt().status(), null, result);
    }
}

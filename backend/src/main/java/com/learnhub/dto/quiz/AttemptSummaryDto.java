package com.learnhub.dto.quiz;

import com.learnhub.domain.AttemptStatus;

import java.time.Instant;

public record AttemptSummaryDto(
        Long id,
        int attemptNumber,
        AttemptStatus status,
        Instant startedAt,
        Instant submittedAt,
        Double score,
        Double maxScore,
        Double percentage,
        Boolean passed
) {}

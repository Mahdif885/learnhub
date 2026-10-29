package com.learnhub.dto.course;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * Sent by the lesson player. Every field is optional.
 *
 * @param positionSeconds current video position, to resume later
 * @param secondsSpent    time spent since the previous update (capped, for statistics)
 * @param completed       true to mark the lesson completed, false to mark it not completed
 */
public record ProgressUpdateRequest(
        @Min(0) @Max(86400) Integer positionSeconds,
        @Min(0) @Max(600) Integer secondsSpent,
        Boolean completed
) {}

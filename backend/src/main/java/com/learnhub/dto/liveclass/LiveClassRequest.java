package com.learnhub.dto.liveclass;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

/**
 * Schedule a virtual class.
 *
 * @param startsAt        start, as an ISO-8601 instant (the browser converts the local time)
 * @param durationMinutes 15 minutes to 4 hours
 */
public record LiveClassRequest(@NotBlank @Size(max = 150) String title, @Size(max = 1000) String description,
                               @NotNull Instant startsAt, @Min(15) @Max(240) int durationMinutes) {
}

package com.learnhub.dto.dashboard;

import java.time.LocalDate;

/** Number of events in the week starting on {@code weekStart} (a Monday). */
public record WeekCount(LocalDate weekStart, long count) {}

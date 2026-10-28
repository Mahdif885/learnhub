package com.learnhub.dto.course;

import jakarta.validation.constraints.NotNull;

import java.util.List;

/** New order of modules or lessons: every id exactly once, first id gets position 0. */
public record ReorderRequest(@NotNull List<Long> ids) {}

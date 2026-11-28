package com.learnhub.dto.note;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Empty or blank content deletes the note. */
public record NoteRequest(@NotNull @Size(max = 10_000) String content) {
}

package com.learnhub.dto.note;

import java.time.Instant;

/** A lesson note; {@code content} is empty and {@code updatedAt} null when there is none yet. */
public record NoteDto(Long lessonId, String lessonTitle, String content, Instant updatedAt) {
}

package com.learnhub.dto.tutor;

import com.learnhub.domain.TutorMessage;
import com.learnhub.domain.TutorRole;

import java.time.Instant;

public record TutorMessageDto(Long id, TutorRole role, String content, Long lessonId, Instant createdAt) {

    public static TutorMessageDto from(TutorMessage m) {
        return new TutorMessageDto(m.getId(), m.getRole(), m.getContent(), m.getLessonId(), m.getCreatedAt());
    }
}

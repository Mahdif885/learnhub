package com.learnhub.dto;

import java.time.Instant;
import java.util.Map;

/**
 * Payload pushed over WebSocket (STOMP).
 *
 * @param type machine-readable event type, e.g. LESSON_COMPLETED, QUIZ_SUBMITTED, CERTIFICATE_ISSUED
 * @param data event-specific values (course id, score...)
 */
public record NotificationMessage(String type, String title, String message, Map<String, Object> data, Instant timestamp) {

    public static NotificationMessage of(String type, String title, String message, Map<String, Object> data) {
        return new NotificationMessage(type, title, message, data, Instant.now());
    }
}

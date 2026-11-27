package com.learnhub.dto;

import java.time.Instant;
import java.util.Map;

/**
 * A notification, as pushed over WebSocket (STOMP) and as listed by GET /me/notifications.
 *
 * @param id   database id for personal notifications, null for course activity events (not stored)
 * @param type machine-readable event type, e.g. LESSON_COMPLETED, QUIZ_SUBMITTED, CERTIFICATE_ISSUED
 * @param data event-specific values (course id, score...)
 */
public record NotificationMessage(Long id, String type, String title, String message, Map<String, Object> data,
                                  boolean read, Instant timestamp) {

    public static NotificationMessage of(String type, String title, String message, Map<String, Object> data) {
        return new NotificationMessage(null, type, title, message, data, false, Instant.now());
    }
}

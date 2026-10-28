package com.learnhub.service;

import com.learnhub.dto.NotificationMessage;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

/**
 * Pushes real-time events to browsers over STOMP.
 *
 * <ul>
 *   <li>Personal notifications: client subscribes to {@code /user/queue/notifications}</li>
 *   <li>Course activity for trainer dashboards: {@code /topic/courses/{courseId}/activity}</li>
 *   <li>Platform statistics for admins: {@code /topic/admin/stats}</li>
 * </ul>
 */
@Service
public class RealtimeNotifier {

    public static final String USER_NOTIFICATIONS = "/queue/notifications";

    private final SimpMessagingTemplate messaging;

    public RealtimeNotifier(SimpMessagingTemplate messaging) {
        this.messaging = messaging;
    }

    /** Sends to one user, identified by email (the STOMP principal name). */
    public void notifyUser(String email, NotificationMessage message) {
        messaging.convertAndSendToUser(email, USER_NOTIFICATIONS, message);
    }

    /** Broadcasts an event to everyone watching a course (its trainer dashboard). */
    public void publishCourseActivity(Long courseId, NotificationMessage message) {
        messaging.convertAndSend("/topic/courses/" + courseId + "/activity", message);
    }

    public void publishAdminStats(Object stats) {
        messaging.convertAndSend("/topic/admin/stats", stats);
    }
}

package com.learnhub.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnhub.domain.Notification;
import com.learnhub.dto.NotificationListDto;
import com.learnhub.dto.NotificationMessage;
import com.learnhub.repository.NotificationRepository;
import com.learnhub.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/**
 * Notifications and real-time events.
 *
 * <ul>
 *   <li>Personal notifications are saved, then pushed to {@code /user/queue/notifications}</li>
 *   <li>Course activity for trainer pages: {@code /topic/courses/{courseId}/activity} (live only)</li>
 *   <li>Platform statistics for admins: {@code /topic/admin/stats} (live only)</li>
 * </ul>
 */
@Service
public class RealtimeNotifier {

    public static final String USER_NOTIFICATIONS = "/queue/notifications";
    private static final Logger log = LoggerFactory.getLogger(RealtimeNotifier.class);

    private final SimpMessagingTemplate messaging;
    private final NotificationRepository notifications;
    private final UserRepository users;
    private final ObjectMapper json;

    public RealtimeNotifier(SimpMessagingTemplate messaging, NotificationRepository notifications, UserRepository users,
                            ObjectMapper json) {
        this.messaging = messaging;
        this.notifications = notifications;
        this.users = users;
        this.json = json;
    }

    /**
     * Saves a notification for one user (identified by email, the STOMP principal name) and pushes it.
     * Called after the business transaction committed, hence its own new transaction.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void notifyUser(String email, NotificationMessage message) {
        NotificationMessage toSend = message;
        var recipient = users.findByEmailIgnoreCase(email);
        if (recipient.isPresent()) {
            Notification n = new Notification();
            n.setRecipient(recipient.get());
            n.setType(message.type());
            n.setTitle(truncate(message.title(), 200));
            n.setMessage(truncate(message.message(), 1000));
            n.setDataJson(write(message.data()));
            notifications.save(n);
            toSend = new NotificationMessage(n.getId(), message.type(), message.title(), message.message(),
                    message.data(), false, n.getCreatedAt());
        }
        messaging.convertAndSendToUser(email, USER_NOTIFICATIONS, toSend);
    }

    /** Broadcasts an event to everyone watching a course (its trainer pages). Not saved. */
    public void publishCourseActivity(Long courseId, NotificationMessage message) {
        messaging.convertAndSend("/topic/courses/" + courseId + "/activity", message);
    }

    public void publishAdminStats(Object stats) {
        messaging.convertAndSend("/topic/admin/stats", stats);
    }

    @Transactional(readOnly = true)
    public NotificationListDto list(Long userId, int limit) {
        var items = notifications.findByRecipientIdOrderByCreatedAtDesc(userId, PageRequest.of(0, Math.min(Math.max(limit, 1), 100)))
                .stream()
                .map(n -> new NotificationMessage(n.getId(), n.getType(), n.getTitle(), n.getMessage(), read(n.getDataJson()),
                        n.isRead(), n.getCreatedAt()))
                .toList();
        return new NotificationListDto(items, notifications.countByRecipientIdAndReadFalse(userId));
    }

    @Transactional
    public void markAllRead(Long userId) {
        notifications.markAllRead(userId);
    }

    private String write(Map<String, Object> data) {
        try {
            return data == null ? null : json.writeValueAsString(data);
        } catch (JsonProcessingException e) {
            log.warn("Notification data not serializable: {}", e.getMessage());
            return null;
        }
    }

    private Map<String, Object> read(String value) {
        if (value == null) {
            return Map.of();
        }
        try {
            return json.readValue(value, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            return Map.of();
        }
    }

    private static String truncate(String value, int max) {
        return value == null ? "" : value.length() <= max ? value : value.substring(0, max - 1) + "…";
    }
}

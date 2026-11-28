package com.learnhub.realtime;

import com.learnhub.security.AppUserPrincipal;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;
import org.springframework.web.socket.messaging.SessionSubscribeEvent;
import org.springframework.web.socket.messaging.SessionUnsubscribeEvent;

import java.security.Principal;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Who is on a lesson right now. A learner's lesson page subscribes to {@code /topic/lessons/{id}/presence};
 * every subscription, unsubscription and disconnection updates the count, which is pushed to everyone on that
 * lesson. Distinct people are counted (two tabs of the same user count once). Only the number is shared,
 * never who. Kept in memory: it describes the present, nothing to store.
 */
@Component
public class PresenceTracker {

    public static final Pattern TOPIC = Pattern.compile("^/topic/lessons/(\\d+)/presence$");

    /** A subscription to a lesson's presence topic. */
    private record Watch(Long lessonId, Long userId) {}

    /** sessionId -> (subscriptionId -> watch) */
    private final Map<String, Map<String, Watch>> sessions = new ConcurrentHashMap<>();
    private final SimpMessagingTemplate messaging;

    public PresenceTracker(SimpMessagingTemplate messaging) {
        this.messaging = messaging;
    }

    /** People on a lesson now. */
    public long count(Long lessonId) {
        return sessions.values().stream()
                .flatMap(subs -> subs.values().stream())
                .filter(w -> w.lessonId().equals(lessonId))
                .map(Watch::userId)
                .filter(Objects::nonNull)
                .distinct()
                .count();
    }

    @EventListener
    public void onSubscribe(SessionSubscribeEvent event) {
        StompHeaderAccessor headers = StompHeaderAccessor.wrap(event.getMessage());
        String destination = headers.getDestination();
        if (destination == null) {
            return;
        }
        Matcher m = TOPIC.matcher(destination);
        Long userId = userId(event.getUser());
        if (!m.matches() || userId == null || headers.getSessionId() == null || headers.getSubscriptionId() == null) {
            return;
        }
        Long lessonId = Long.valueOf(m.group(1));
        sessions.computeIfAbsent(headers.getSessionId(), id -> new ConcurrentHashMap<>())
                .put(headers.getSubscriptionId(), new Watch(lessonId, userId));
        publishSoon(lessonId);
    }

    @EventListener
    public void onUnsubscribe(SessionUnsubscribeEvent event) {
        StompHeaderAccessor headers = StompHeaderAccessor.wrap(event.getMessage());
        Map<String, Watch> subs = headers.getSessionId() == null ? null : sessions.get(headers.getSessionId());
        if (subs != null && headers.getSubscriptionId() != null) {
            Watch removed = subs.remove(headers.getSubscriptionId());
            if (removed != null) {
                publishSoon(removed.lessonId());
            }
        }
    }

    @EventListener
    public void onDisconnect(SessionDisconnectEvent event) {
        Map<String, Watch> subs = sessions.remove(event.getSessionId());
        if (subs != null) {
            subs.values().stream().map(Watch::lessonId).distinct().forEach(this::publishSoon);
        }
    }

    /**
     * Pushes the new count a moment later: the subscription event is raised before the broker registers the
     * subscription, and the newcomer must receive the count too.
     */
    private void publishSoon(Long lessonId) {
        Thread.ofVirtual().name("presence").start(() -> {
            try {
                Thread.sleep(300);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            messaging.convertAndSend("/topic/lessons/" + lessonId + "/presence", new PresenceDto(lessonId, count(lessonId)));
        });
    }

    private static Long userId(Principal user) {
        if (user instanceof UsernamePasswordAuthenticationToken token && token.getPrincipal() instanceof AppUserPrincipal p) {
            return p.id();
        }
        return null;
    }

    /** Pushed on the presence topic: how many people are on the lesson, the receiver included. */
    public record PresenceDto(Long lessonId, long count) {}
}

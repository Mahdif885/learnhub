package com.learnhub.config;

import com.learnhub.domain.Role;
import io.jsonwebtoken.Claims;
import com.learnhub.security.AppUserDetailsService;
import com.learnhub.security.AppUserPrincipal;
import com.learnhub.security.JwtService;
import com.learnhub.live.LiveQuizService;
import com.learnhub.service.QaService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Component;

import java.security.Principal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Authenticates WebSocket sessions with the same JWT as the REST API.
 *
 * <p>The client sends {@code Authorization: Bearer <token>} as a STOMP CONNECT header
 * (browsers cannot set headers on the WebSocket handshake itself). Subscriptions to
 * dashboard topics are restricted by role; lesson Q&amp;A and presence topics to users who may open the lesson;
 * a live quiz topic to the trainer running it.</p>
 */
@Component
public class StompAuthChannelInterceptor implements ChannelInterceptor {

    private final JwtService jwtService;
    /** Questions and answers, and presence, of a lesson: for those who may open it. */
    private static final Pattern LESSON_QUESTIONS = Pattern.compile("^/topic/lessons/(\\d+)/(questions|presence)$");

    private final AppUserDetailsService userDetailsService;
    // Lazy: QaService sends WebSocket messages, so it depends on the broker this interceptor is part of
    private final ObjectProvider<QaService> qa;
    private final ObjectProvider<LiveQuizService> live;

    public StompAuthChannelInterceptor(JwtService jwtService, AppUserDetailsService userDetailsService,
                                       ObjectProvider<QaService> qa, ObjectProvider<LiveQuizService> live) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.qa = qa;
        this.live = live;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }
        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            accessor.setUser(authenticate(accessor.getFirstNativeHeader("Authorization")));
        } else if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            checkSubscription(accessor.getUser(), accessor.getDestination());
        }
        return message;
    }

    private Principal authenticate(String header) {
        if (header == null || !header.startsWith("Bearer ")) {
            throw new MessageDeliveryException("Missing bearer token");
        }
        Claims claims = jwtService.claims(header.substring(7))
                .filter(c -> c.getSubject() != null)
                .orElseThrow(() -> new MessageDeliveryException("Invalid or expired token"));
        AppUserPrincipal principal = userDetailsService.loadUserByUsername(claims.getSubject());
        if (!principal.isEnabled() || jwtService.isStale(claims, principal)) {
            throw new MessageDeliveryException("Session ended");
        }
        return new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
    }

    private void checkSubscription(Principal user, String destination) {
        if (destination == null) {
            return;
        }
        Role role = roleOf(user);
        if (destination.startsWith("/topic/admin") && role != Role.ADMIN) {
            throw new MessageDeliveryException("Admin topic requires the ADMIN role");
        }
        if (destination.startsWith("/topic/courses/") && role == Role.APPRENANT) {
            throw new MessageDeliveryException("Course activity is reserved to trainers");
        }
        if (destination.startsWith("/topic/live/")
                && !live.getObject().isHost(destination.substring("/topic/live/".length()), principal(user).id())) {
            throw new MessageDeliveryException("Live session reserved to its trainer");
        }
        if (destination.startsWith("/topic/lessons/")) {
            Matcher m = LESSON_QUESTIONS.matcher(destination);
            if (!m.matches() || !qa.getObject().canWatch(Long.valueOf(m.group(1)), principal(user))) {
                throw new MessageDeliveryException("Lesson not accessible");
            }
        }
    }

    private Role roleOf(Principal user) {
        return principal(user).role();
    }

    private AppUserPrincipal principal(Principal user) {
        if (user instanceof UsernamePasswordAuthenticationToken token
                && token.getPrincipal() instanceof AppUserPrincipal principal) {
            return principal;
        }
        throw new MessageDeliveryException("Not authenticated");
    }
}

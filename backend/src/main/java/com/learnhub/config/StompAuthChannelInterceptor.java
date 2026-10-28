package com.learnhub.config;

import com.learnhub.domain.Role;
import com.learnhub.security.AppUserDetailsService;
import com.learnhub.security.AppUserPrincipal;
import com.learnhub.security.JwtService;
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

/**
 * Authenticates WebSocket sessions with the same JWT as the REST API.
 *
 * <p>The client sends {@code Authorization: Bearer <token>} as a STOMP CONNECT header
 * (browsers cannot set headers on the WebSocket handshake itself). Subscriptions to
 * dashboard topics are restricted by role.</p>
 */
@Component
public class StompAuthChannelInterceptor implements ChannelInterceptor {

    private final JwtService jwtService;
    private final AppUserDetailsService userDetailsService;

    public StompAuthChannelInterceptor(JwtService jwtService, AppUserDetailsService userDetailsService) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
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
        String email = jwtService.validateAndGetSubject(header.substring(7))
                .orElseThrow(() -> new MessageDeliveryException("Invalid or expired token"));
        AppUserPrincipal principal = userDetailsService.loadUserByUsername(email);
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
    }

    private Role roleOf(Principal user) {
        if (user instanceof UsernamePasswordAuthenticationToken token
                && token.getPrincipal() instanceof AppUserPrincipal principal) {
            return principal.role();
        }
        throw new MessageDeliveryException("Not authenticated");
    }
}

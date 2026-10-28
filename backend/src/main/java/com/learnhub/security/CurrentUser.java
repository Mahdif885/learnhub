package com.learnhub.security;

import com.learnhub.domain.Role;
import com.learnhub.exception.ApiException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Convenience access to the authenticated user from JAX-RS resources and services.
 */
@Component
public class CurrentUser {

    public AppUserPrincipal get() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AppUserPrincipal principal) {
            return principal;
        }
        throw ApiException.unauthorized("Authentication required");
    }

    /** The authenticated user, or empty on public endpoints called without a token. */
    public Optional<AppUserPrincipal> optional() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AppUserPrincipal principal) {
            return Optional.of(principal);
        }
        return Optional.empty();
    }

    public Long id() {
        return get().id();
    }

    public boolean hasRole(Role role) {
        return get().role() == role;
    }
}

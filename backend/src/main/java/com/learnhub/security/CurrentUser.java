package com.learnhub.security;

import com.learnhub.domain.Role;
import com.learnhub.exception.ApiException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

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

    public Long id() {
        return get().id();
    }

    public boolean hasRole(Role role) {
        return get().role() == role;
    }
}

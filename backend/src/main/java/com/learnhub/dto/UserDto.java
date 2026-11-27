package com.learnhub.dto;

import com.learnhub.domain.Role;
import com.learnhub.domain.User;

import java.time.Instant;

/** Public view of an account (never exposes the password hash). */
/**
 * @param emailVerified the owner confirmed the address through the link sent at sign-up
 */
public record UserDto(Long id, String email, String firstName, String lastName, Role role, String bio, Instant createdAt,
                      boolean emailVerified) {

    public static UserDto from(User user) {
        return new UserDto(user.getId(), user.getEmail(), user.getFirstName(), user.getLastName(),
                user.getRole(), user.getBio(), user.getCreatedAt(), user.isEmailVerified());
    }
}

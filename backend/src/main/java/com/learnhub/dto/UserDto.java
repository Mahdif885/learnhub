package com.learnhub.dto;

import com.learnhub.domain.Role;
import com.learnhub.domain.User;

import java.time.Instant;

/** Public view of an account (never exposes the password hash). */
public record UserDto(Long id, String email, String firstName, String lastName, Role role, String bio, Instant createdAt) {

    public static UserDto from(User user) {
        return new UserDto(user.getId(), user.getEmail(), user.getFirstName(), user.getLastName(),
                user.getRole(), user.getBio(), user.getCreatedAt());
    }
}

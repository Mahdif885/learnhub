package com.learnhub.dto.dashboard;

import com.learnhub.domain.Role;
import com.learnhub.domain.User;

import java.time.Instant;

public record AdminUserDto(Long id, String email, String firstName, String lastName, Role role, boolean enabled,
                           Instant createdAt) {

    public static AdminUserDto from(User u) {
        return new AdminUserDto(u.getId(), u.getEmail(), u.getFirstName(), u.getLastName(), u.getRole(), u.isEnabled(),
                u.getCreatedAt());
    }
}

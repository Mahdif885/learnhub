package com.learnhub.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * A sign-up waiting for its e-mail confirmation. No account exists until the link is clicked: then the user is
 * created from these details and this row is deleted. Only the SHA-256 of the link's token is stored, and the
 * password is already hashed.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "pending_registrations")
public class PendingRegistration extends BaseEntity {

    @Column(nullable = false, unique = true, length = 180)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false, length = 80)
    private String firstName;

    @Column(nullable = false, length = 80)
    private String lastName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(nullable = false)
    private Instant expiresAt;

    /** When the last confirmation e-mail was sent, to limit resends to one a minute. */
    @Column(nullable = false)
    private Instant sentAt;
}

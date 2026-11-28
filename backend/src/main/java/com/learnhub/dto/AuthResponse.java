package com.learnhub.dto;

import java.time.Instant;

/**
 * Returned on login/register: the JWT to send as "Authorization: Bearer ..." and the user profile.
 *
 * @param verificationRequired the e-mail address must be confirmed first: no token (and, for a sign-up, no account
 *                             yet) until the link is clicked
 */
public record AuthResponse(String token, Instant expiresAt, UserDto user, boolean verificationRequired) {

    public AuthResponse(String token, Instant expiresAt, UserDto user) {
        this(token, expiresAt, user, false);
    }

    /** Sign-up recorded: the account is created when the e-mailed link is clicked. */
    public static AuthResponse pendingVerification() {
        return new AuthResponse(null, null, null, true);
    }
}

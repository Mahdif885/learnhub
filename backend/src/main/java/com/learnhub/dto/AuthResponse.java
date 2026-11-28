package com.learnhub.dto;

import java.time.Instant;

/**
 * Returned on login/register: the JWT to send as "Authorization: Bearer ..." and the user profile.
 *
 * @param verificationRequired the account must confirm its e-mail address first: no token is given until then
 */
public record AuthResponse(String token, Instant expiresAt, UserDto user, boolean verificationRequired) {

    public AuthResponse(String token, Instant expiresAt, UserDto user) {
        this(token, expiresAt, user, false);
    }

    /** Sign-up done, but the address must be confirmed before the first login. */
    public static AuthResponse pendingVerification(UserDto user) {
        return new AuthResponse(null, null, user, true);
    }
}

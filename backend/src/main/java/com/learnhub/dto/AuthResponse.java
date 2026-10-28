package com.learnhub.dto;

import java.time.Instant;

/** Returned on login/register: the JWT to send as "Authorization: Bearer ..." and the user profile. */
public record AuthResponse(String token, Instant expiresAt, UserDto user) {}

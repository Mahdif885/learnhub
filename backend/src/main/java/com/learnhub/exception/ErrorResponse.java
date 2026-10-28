package com.learnhub.exception;

import java.time.Instant;
import java.util.Map;

/**
 * JSON body of every error returned by the API, so the frontend can handle errors uniformly.
 *
 * @param fieldErrors validation messages per field, empty when not a validation error
 */
public record ErrorResponse(Instant timestamp, int status, String error, String message, Map<String, String> fieldErrors) {

    public static ErrorResponse of(int status, String error, String message) {
        return new ErrorResponse(Instant.now(), status, error, message, Map.of());
    }
}

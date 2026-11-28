package com.learnhub.exception;

import jakarta.ws.rs.core.Response;

/**
 * Business error carrying an HTTP status. Thrown from services, converted to JSON by
 * {@link ApiExceptionMapper}.
 */
public class ApiException extends RuntimeException {

    private final Response.Status status;
    private final String code;

    public ApiException(Response.Status status, String message) {
        this(status, message, null);
    }

    /** @param code machine-readable reason the client can act on (sent as {@code error}), e.g. EMAIL_NOT_VERIFIED */
    public ApiException(Response.Status status, String message, String code) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public Response.Status getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }

    public static ApiException notFound(String message) {
        return new ApiException(Response.Status.NOT_FOUND, message);
    }

    public static ApiException badRequest(String message) {
        return new ApiException(Response.Status.BAD_REQUEST, message);
    }

    public static ApiException conflict(String message) {
        return new ApiException(Response.Status.CONFLICT, message);
    }

    public static ApiException forbidden(String message) {
        return new ApiException(Response.Status.FORBIDDEN, message);
    }

    public static ApiException unauthorized(String message) {
        return new ApiException(Response.Status.UNAUTHORIZED, message);
    }
}

package com.learnhub.exception;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/** Converts {@link ApiException} into a JSON {@link ErrorResponse}. */
@Provider
public class ApiExceptionMapper implements ExceptionMapper<ApiException> {

    @Override
    public Response toResponse(ApiException e) {
        Response.Status status = e.getStatus();
        return Response.status(status)
                .type(MediaType.APPLICATION_JSON_TYPE)
                .entity(ErrorResponse.of(status.getStatusCode(), e.getCode() != null ? e.getCode() : status.getReasonPhrase(), e.getMessage()))
                .build();
    }
}

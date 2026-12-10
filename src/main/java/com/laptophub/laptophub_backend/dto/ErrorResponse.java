package com.laptophub.laptophub_backend.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.laptophub.laptophub_backend.dto.FieldErrorResponse;

import java.time.Instant;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(

        boolean success,
        int status,
        String code,
        String message,
        String path,
        String traceId,
        Instant timestamp,
        List<FieldErrorResponse> errors

) {

    public ErrorResponse {
        errors = errors == null
                ? null
                : List.copyOf(errors);
    }

    public static ErrorResponse of(
            int status,
            String code,
            String message,
            String path,
            String traceId
    ) {
        return of(
                status,
                code,
                message,
                path,
                traceId,
                null
        );
    }

    public static ErrorResponse of(
            int status,
            String code,
            String message,
            String path,
            String traceId,
            List<FieldErrorResponse> errors
    ) {
        return new ErrorResponse(
                false,
                status,
                code,
                message,
                path,
                traceId,
                Instant.now(),
                errors
        );
    }
}
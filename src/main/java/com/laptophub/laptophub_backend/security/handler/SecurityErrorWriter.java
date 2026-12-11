package com.laptophub.laptophub_backend.security.handler;

import com.laptophub.laptophub_backend.constant.ApiConstants;
import com.laptophub.laptophub_backend.dto.ErrorResponse;
import com.laptophub.laptophub_backend.enums.ErrorCode;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.MDC;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

public class SecurityErrorWriter {

    private final ObjectMapper objectMapper;

    public SecurityErrorWriter(
            ObjectMapper objectMapper
    ) {

        this.objectMapper = objectMapper;
    }

    public void write(

            HttpServletRequest request,

            HttpServletResponse response,

            HttpStatus status,

            ErrorCode errorCode,

            String message

    ) throws IOException {

        if (response.isCommitted()) {

            return;
        }

        String traceId =
                MDC.get(ApiConstants.TRACE_ID_KEY);

        if (traceId == null || traceId.isBlank()) {

            traceId = response.getHeader(
                    ApiConstants.TRACE_ID_HEADER
            );
        }

        ErrorResponse error = ErrorResponse.of(

                status.value(),

                errorCode.name(),

                message,

                request.getRequestURI(),

                traceId
        );

        response.setStatus(status.value());

        response.setContentType(
                MediaType.APPLICATION_JSON_VALUE
        );

        response.setCharacterEncoding(
                StandardCharsets.UTF_8.name()
        );

        response.setHeader(
                HttpHeaders.CACHE_CONTROL,
                "no-store"
        );

        objectMapper.writeValue(

                response.getOutputStream(),

                error
        );
    }
}
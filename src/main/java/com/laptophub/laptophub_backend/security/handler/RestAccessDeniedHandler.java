package com.laptophub.laptophub_backend.security.handler;

import com.laptophub.laptophub_backend.enums.ErrorCode;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpStatus;

import org.springframework.security.access.AccessDeniedException;

import org.springframework.security.web.access.AccessDeniedHandler;

import java.io.IOException;

public class RestAccessDeniedHandler
        implements AccessDeniedHandler {

    private final SecurityErrorWriter errorWriter;

    public RestAccessDeniedHandler(
            SecurityErrorWriter errorWriter
    ) {

        this.errorWriter = errorWriter;
    }

    @Override
    public void handle(

            HttpServletRequest request,

            HttpServletResponse response,

            AccessDeniedException exception

    ) throws IOException {

        if (response.isCommitted()) {

            return;
        }

        errorWriter.write(

                request,

                response,

                HttpStatus.FORBIDDEN,

                ErrorCode.ACCESS_DENIED,

                "You do not have permission to access this resource"
        );
    }
}
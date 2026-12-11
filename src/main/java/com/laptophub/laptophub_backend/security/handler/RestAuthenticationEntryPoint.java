package com.laptophub.laptophub_backend.security.handler;

import com.laptophub.laptophub_backend.enums.ErrorCode;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;

import org.springframework.security.core.AuthenticationException;

import org.springframework.security.oauth2.core.OAuth2AuthenticationException;

import org.springframework.security.web.AuthenticationEntryPoint;

import java.io.IOException;

public class RestAuthenticationEntryPoint
        implements AuthenticationEntryPoint {

    private final SecurityErrorWriter errorWriter;

    public RestAuthenticationEntryPoint(
            SecurityErrorWriter errorWriter
    ) {

        this.errorWriter = errorWriter;
    }

    @Override
    public void commence(

            HttpServletRequest request,

            HttpServletResponse response,

            AuthenticationException exception

    ) throws IOException {

        if (response.isCommitted()) {

            return;
        }

        // Default response for missing authentication.

        HttpStatus status =
                HttpStatus.UNAUTHORIZED;

        ErrorCode errorCode =
                ErrorCode.AUTHENTICATION_REQUIRED;

        String message =
                "Authentication is required";

        String challenge = "Bearer";

        // OAuth2 bearer-token authentication errors.

        if (exception instanceof
                OAuth2AuthenticationException oauth2Exception) {

            String oauth2ErrorCode =
                    oauth2Exception
                            .getError()
                            .getErrorCode();

            if ("invalid_token".equals(oauth2ErrorCode)) {

                status = HttpStatus.UNAUTHORIZED;

                errorCode =
                        ErrorCode.INVALID_ACCESS_TOKEN;

                message =
                        "Access token is invalid or expired";

                challenge =
                        "Bearer error=\"invalid_token\"";

            } else if (
                    "invalid_request".equals(oauth2ErrorCode)
            ) {

                status = HttpStatus.BAD_REQUEST;

                errorCode =
                        ErrorCode.INVALID_AUTHENTICATION_REQUEST;

                message =
                        "Invalid authentication request";

                challenge =
                        "Bearer error=\"invalid_request\"";
            }
        }

        response.setHeader(

                HttpHeaders.WWW_AUTHENTICATE,

                challenge
        );

        errorWriter.write(

                request,

                response,

                status,

                errorCode,

                message
        );
    }
}
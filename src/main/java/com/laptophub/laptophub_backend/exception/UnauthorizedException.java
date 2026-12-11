package com.laptophub.laptophub_backend.exception;

import com.laptophub.laptophub_backend.enums.ErrorCode;

import org.springframework.http.HttpStatus;

public class UnauthorizedException extends BaseException {

    public UnauthorizedException(String message) {

        super(
                ErrorCode.INVALID_CREDENTIALS,
                message,
                HttpStatus.UNAUTHORIZED
        );
    }

    public UnauthorizedException(
            ErrorCode code,
            String message
    ) {

        super(
                code,
                message,
                HttpStatus.UNAUTHORIZED
        );
    }
}
package com.laptophub.laptophub_backend.exception;

import com.laptophub.laptophub_backend.enums.ErrorCode;

import org.springframework.http.HttpStatus;

public class TooManyRequestsException
        extends BaseException {

    public TooManyRequestsException(
            ErrorCode code,
            String message
    ) {

        super(
                code,
                message,
                HttpStatus.TOO_MANY_REQUESTS
        );
    }
}
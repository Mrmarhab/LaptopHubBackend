package com.laptophub.laptophub_backend.exception;

import com.laptophub.laptophub_backend.enums.ErrorCode;

import org.springframework.http.HttpStatus;

public class ForbiddenException
        extends BaseException {

    public ForbiddenException(String message) {

        super(

                ErrorCode.ACCESS_DENIED,

                message,

                HttpStatus.FORBIDDEN
        );
    }

    public ForbiddenException(
            ErrorCode code,
            String message
    ) {

        super(

                code,

                message,

                HttpStatus.FORBIDDEN
        );
    }
}
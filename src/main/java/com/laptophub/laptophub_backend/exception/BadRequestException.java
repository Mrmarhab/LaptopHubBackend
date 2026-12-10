package com.laptophub.laptophub_backend.exception;

import com.laptophub.laptophub_backend.enums.ErrorCode;
import org.springframework.http.HttpStatus;

public class BadRequestException extends BaseException {

    public BadRequestException(String message) {
        this(ErrorCode.BAD_REQUEST, message);
    }

    public BadRequestException(
            ErrorCode code,
            String message
    ) {
        super(code, message, HttpStatus.BAD_REQUEST);
    }

    public BadRequestException(
            String code,
            String message
    ) {
        super(code, message, HttpStatus.BAD_REQUEST);
    }
}
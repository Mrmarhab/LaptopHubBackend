package com.laptophub.laptophub_backend.exception;

import com.laptophub.laptophub_backend.enums.ErrorCode;
import org.springframework.http.HttpStatus;

public class ConflictException extends BaseException {

    public ConflictException(String message) {
        this(ErrorCode.CONFLICT, message);
    }

    public ConflictException(
            ErrorCode code,
            String message
    ) {
        super(code, message, HttpStatus.CONFLICT);
    }

    public ConflictException(
            String code,
            String message
    ) {
        super(code, message, HttpStatus.CONFLICT);
    }
}
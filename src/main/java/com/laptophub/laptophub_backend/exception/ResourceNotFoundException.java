package com.laptophub.laptophub_backend.exception;

import com.laptophub.laptophub_backend.enums.ErrorCode;
import org.springframework.http.HttpStatus;

public class ResourceNotFoundException extends BaseException {

    public ResourceNotFoundException(String message) {
        this(ErrorCode.RESOURCE_NOT_FOUND, message);
    }

    public ResourceNotFoundException(
            ErrorCode code,
            String message
    ) {
        super(code, message, HttpStatus.NOT_FOUND);
    }

    public ResourceNotFoundException(
            String code,
            String message
    ) {
        super(code, message, HttpStatus.NOT_FOUND);
    }
}
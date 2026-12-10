package com.laptophub.laptophub_backend.exception;

import com.laptophub.laptophub_backend.enums.ErrorCode;
import org.springframework.http.HttpStatus;
import java.util.Objects;
public abstract class BaseException extends RuntimeException {
    private final String code;
    private final HttpStatus status;
    protected BaseException(String code, String message, HttpStatus status) {
        super(Objects.requireNonNull(message));
        this.code = Objects.requireNonNull(code);
        this.status = Objects.requireNonNull(status);
    }
    protected BaseException(ErrorCode code, String message, HttpStatus status) {
        this(code.name(), message, status);
    }
    public String getCode() { return code; }
    public HttpStatus getStatus() { return status; }
}

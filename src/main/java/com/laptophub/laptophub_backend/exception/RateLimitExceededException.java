package com.laptophub.laptophub_backend.exception;

import com.laptophub.laptophub_backend.enums.ErrorCode;

import org.springframework.http.HttpStatus;

public class RateLimitExceededException
        extends BaseException {

    private final long retryAfterSeconds;

    public RateLimitExceededException(

            ErrorCode code,

            String message,

            long retryAfterSeconds

    ) {

        super(
                code,
                message,
                HttpStatus.TOO_MANY_REQUESTS
        );

        this.retryAfterSeconds =
                Math.max(1, retryAfterSeconds);
    }

    public long getRetryAfterSeconds() {

        return retryAfterSeconds;
    }
}
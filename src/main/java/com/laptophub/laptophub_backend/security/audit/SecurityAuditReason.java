package com.laptophub.laptophub_backend.security.audit;

import com.laptophub.laptophub_backend.exception.BaseException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;

/** Closed vocabulary: never persist exception messages or request bodies. */
public enum SecurityAuditReason {
    COMPLETED,
    REQUEST_PROCESSED,
    INVALID_CREDENTIALS,
    INVALID_REFRESH_TOKEN,
    INVALID_SESSION,
    SESSION_REVOKED,
    EMAIL_ALREADY_EXISTS,
    PASSWORD_MISMATCH,
    INVALID_PASSWORD_LENGTH,
    INVALID_PASSWORD_SIZE,
    INVALID_PHONE_NUMBER,
    INVALID_EMAIL_VERIFICATION_TOKEN,
    EMAIL_VERIFICATION_COOLDOWN,
    PHONE_NUMBER_REQUIRED,
    INVALID_PHONE_OTP,
    PHONE_OTP_COOLDOWN,
    PHONE_OTP_RATE_LIMIT,
    INVALID_PASSWORD_RESET_TOKEN,
    LOGIN_ATTEMPT_LIMIT_EXCEEDED,
    RATE_LIMIT_EXCEEDED,
    AUTHENTICATION_REQUIRED,
    INVALID_ACCESS_TOKEN,
    INVALID_AUTHENTICATION_REQUEST,
    ACCESS_DENIED,
    TOKEN_REUSE_DETECTED,
    ACCOUNT_RECOVERY_THROTTLED,
    OPERATION_REJECTED,
    UNEXPECTED_ERROR;

    static SecurityAuditReason fromFailure(Exception exception) {
        if (exception instanceof BaseException base) {
            String code = base.getCode();
            if (code != null) {
                try {
                    return SecurityAuditReason.valueOf(code);
                } catch (IllegalArgumentException ignored) {
                    // Only allow the predefined audit reason codes.
                }
            }
            return OPERATION_REJECTED;
        }
        if (exception instanceof AccessDeniedException) {
            return ACCESS_DENIED;
        }
        if (exception instanceof AuthenticationException) {
            return AUTHENTICATION_REQUIRED;
        }
        return UNEXPECTED_ERROR;
    }
}

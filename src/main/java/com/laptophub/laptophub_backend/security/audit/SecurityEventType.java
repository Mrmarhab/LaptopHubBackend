package com.laptophub.laptophub_backend.security.audit;

import static com.laptophub.laptophub_backend.security.audit.SecurityAuditOutcome.*;

public enum SecurityEventType {

    // ======================================================
    // REGISTRATION
    // ======================================================

    REGISTRATION_SUCCESS(SUCCESS),
    REGISTRATION_FAILURE(FAILURE),

    // ======================================================
    // LOGIN
    // ======================================================

    LOGIN_SUCCESS(SUCCESS),
    LOGIN_FAILURE(FAILURE),

    // ======================================================
    // TOKEN REFRESH
    // ======================================================

    REFRESH_SUCCESS(SUCCESS),
    REFRESH_FAILURE(FAILURE),
    REFRESH_TOKEN_REUSE(DENIED),

    // ======================================================
    // LOGOUT
    // ======================================================

    LOGOUT(SUCCESS),
    LOGOUT_ALL(SUCCESS),
    LOGOUT_FAILURE(FAILURE),

    // ======================================================
    // EMAIL VERIFICATION
    // ======================================================

    EMAIL_VERIFICATION_REQUESTED(SUCCESS),
    EMAIL_VERIFICATION_REQUEST_FAILED(FAILURE),
    EMAIL_VERIFIED(SUCCESS),
    EMAIL_VERIFICATION_FAILED(FAILURE),

    // ======================================================
    // PHONE VERIFICATION
    // ======================================================

    PHONE_OTP_REQUESTED(SUCCESS),
    PHONE_OTP_REQUEST_FAILED(FAILURE),
    PHONE_VERIFIED(SUCCESS),
    PHONE_VERIFICATION_FAILED(FAILURE),

    // ======================================================
    // PASSWORD RESET
    // ======================================================

    PASSWORD_RESET_REQUESTED(SUCCESS),
    PASSWORD_RESET_REQUEST_FAILED(FAILURE),
    PASSWORD_RESET_SUCCESS(SUCCESS),
    PASSWORD_RESET_FAILURE(FAILURE),

    // ======================================================
    // AUTHENTICATION AND AUTHORIZATION
    // ======================================================

    AUTHENTICATION_FAILURE(FAILURE),
    ACCESS_DENIED(DENIED),
    RATE_LIMIT_EXCEEDED(DENIED),

    // ======================================================
    // MFA
    // ======================================================

    MFA_ENABLED(SUCCESS),
    MFA_SUCCESS(SUCCESS),
    MFA_FAILURE(FAILURE),

    // ======================================================
    // PHASE 04 — ACCOUNT SETTINGS
    // ======================================================

    PASSWORD_CHANGED(SUCCESS),

    EMAIL_CHANGE_REQUESTED(SUCCESS),
    EMAIL_CHANGE_COMPLETED(SUCCESS),

    PHONE_CHANGE_REQUESTED(SUCCESS),
    PHONE_CHANGE_COMPLETED(SUCCESS),
    DELIVERY_STAFF_CREATED(SUCCESS),
    ACCOUNT_ENABLED(SUCCESS),
    ACCOUNT_DISABLED(SUCCESS),

    PROFILE_UPDATED(SUCCESS),

    ADDRESS_CREATED(SUCCESS),
    ADDRESS_UPDATED(SUCCESS),
    ADDRESS_DELETED(SUCCESS),
    ADDRESS_DEFAULT_CHANGED(SUCCESS),

    PROFILE_ADDRESS_OPERATION_FAILED(FAILURE),
    ACCOUNT_MANAGEMENT_OPERATION_FAILED(FAILURE);

    // ======================================================
    // ENUM FIELD
    // ======================================================

    private final SecurityAuditOutcome outcome;

    // ======================================================
    // CONSTRUCTOR
    // ======================================================

    SecurityEventType(SecurityAuditOutcome outcome) {

        this.outcome = outcome;
    }

    // ======================================================
    // GETTER
    // ======================================================

    public SecurityAuditOutcome getOutcome() {

        return outcome;
    }
}
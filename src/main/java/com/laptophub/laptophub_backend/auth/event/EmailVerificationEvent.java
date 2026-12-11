package com.laptophub.laptophub_backend.auth.event;

import java.time.Instant;

public record EmailVerificationEvent(

        String email,

        String token,

        Instant expiresAt

) {

    @Override
    public String toString() {

        return "EmailVerificationEvent[REDACTED]";
    }
}
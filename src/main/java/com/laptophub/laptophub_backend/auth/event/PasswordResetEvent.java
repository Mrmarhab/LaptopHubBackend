package com.laptophub.laptophub_backend.auth.event;

import java.time.Instant;

public record PasswordResetEvent(

        String email,

        String token,

        Instant expiresAt

) {

    @Override
    public String toString() {

        return "PasswordResetEvent[REDACTED]";
    }
}
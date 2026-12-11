package com.laptophub.laptophub_backend.auth.dto.response;

import com.laptophub.laptophub_backend.auth.enums.Role;

import java.time.Instant;
import java.util.UUID;

public record LoginResponse(

        String accessToken,

        String refreshToken,

        String tokenType,

        long expiresIn,

        Instant refreshTokenExpiresAt,

        UUID userId,

        String email,

        Role role,

        boolean emailVerified,

        boolean phoneVerified

) {

    @Override
    public String toString() {

        return "LoginResponse[REDACTED]";
    }
}
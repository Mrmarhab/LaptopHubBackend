package com.laptophub.laptophub_backend.auth.dto.response;

import java.time.Instant;

public record RefreshTokenResponse(

        String accessToken,

        String refreshToken,

        String tokenType,

        long expiresIn,

        Instant refreshTokenExpiresAt

) {

    @Override
    public String toString() {

        return "RefreshTokenResponse[REDACTED]";
    }
}
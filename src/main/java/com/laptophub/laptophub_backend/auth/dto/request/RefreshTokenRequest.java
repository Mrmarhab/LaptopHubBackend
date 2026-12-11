package com.laptophub.laptophub_backend.auth.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RefreshTokenRequest(

        @NotBlank(message = "Refresh token is required")

        @Size(
                min = 43,
                max = 43,
                message = "Invalid refresh token format"
        )

        @Pattern(
                regexp = "^[A-Za-z0-9_-]{43}$",
                message = "Invalid refresh token format"
        )

        @JsonProperty(
                access = JsonProperty.Access.WRITE_ONLY
        )

        String refreshToken

) {

    @Override
    public String toString() {

        return "RefreshTokenRequest[REDACTED]";
    }
}
package com.laptophub.laptophub_backend.auth.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record EmailVerificationRequest(

        @NotBlank(
                message = "Verification token is required"
        )

        @Size(
                min = 43,
                max = 43,
                message = "Invalid verification token format"
        )

        @Pattern(
                regexp = "^[A-Za-z0-9_-]{43}$",
                message = "Invalid verification token format"
        )

        @JsonProperty(
                access = JsonProperty.Access.WRITE_ONLY
        )

        String token

) {

    @Override
    public String toString() {

        return "EmailVerificationRequest[REDACTED]";
    }
}
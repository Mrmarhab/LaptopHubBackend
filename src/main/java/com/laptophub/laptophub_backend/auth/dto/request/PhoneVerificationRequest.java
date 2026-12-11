package com.laptophub.laptophub_backend.auth.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record PhoneVerificationRequest(

        @NotBlank(
                message = "OTP is required"
        )

        @Pattern(
                regexp = "^[0-9]{6}$",
                message = "OTP must contain exactly six digits"
        )

        @JsonProperty(
                access = JsonProperty.Access.WRITE_ONLY
        )

        String otp

) {

    @Override
    public String toString() {

        return "PhoneVerificationRequest[otp=REDACTED]";
    }
}
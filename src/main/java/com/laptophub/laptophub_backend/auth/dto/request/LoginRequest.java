package com.laptophub.laptophub_backend.auth.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(

        @NotBlank(message = "Email is required")
        @Email(message = "Enter a valid email address")
        @Size(max = 254, message = "Email is too long")
        String email,

        @NotBlank(message = "Password is required")
        @Size(max = 72, message = "Password is too long")
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        String password

) {

    @Override
    public String toString() {
        return "LoginRequest[REDACTED]";
    }
}
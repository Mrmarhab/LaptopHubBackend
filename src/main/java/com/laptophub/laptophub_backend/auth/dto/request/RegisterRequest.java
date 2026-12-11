package com.laptophub.laptophub_backend.auth.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.laptophub.laptophub_backend.validation.annotation.ValidPhoneNumber;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(

        @NotBlank(message = "Email is required")
        @Email(message = "Enter a valid email address")
        @Size(max = 254, message = "Email is too long")
        String email,

        @NotBlank(message = "Phone number is required")
        @ValidPhoneNumber
        String phoneNumber,

        @NotBlank(message = "Password is required")
        @Size(max = 72, message = "Password is too long")
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        String password,

        @NotBlank(message = "Confirm password is required")
        @Size(max = 72, message = "Confirm password is too long")
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        String confirmPassword

) {

    @Override
    public String toString() {
        return "RegisterRequest[REDACTED]";
    }
}
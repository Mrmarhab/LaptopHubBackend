package com.laptophub.laptophub_backend.security.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "app.security")
public record SecurityProperties(

        // Password security

        @Min(10)
        @Max(16)
        int bcryptStrength,

        @Min(15)
        @Max(72)
        int passwordMinLength,

        @Min(15)
        @Max(72)
        int passwordMaxBytes,

        // JWT configuration

        @NotBlank
        String jwtIssuer,

        @NotBlank
        String jwtAudience,

        @NotNull
        Duration accessTokenExpiration,

        @NotNull
        Duration refreshTokenExpiration,

        // OTP configuration

        @Min(6)
        @Max(8)
        int otpLength,

        @NotNull
        Duration otpExpiration,

        @Min(1)
        @Max(10)
        int otpMaxAttempts,

        @NotNull
        Duration otpResendCooldown,

        // Email verification

        @NotNull
        Duration emailVerificationExpiration,

        // Password reset

        @NotNull
        Duration passwordResetExpiration,

        // Login rate limiting

        @Min(1)
        @Max(10)
        int loginMaxAttempts,

        @NotNull
        Duration loginAttemptWindow

) {

    public SecurityProperties {

        if (passwordMinLength > passwordMaxBytes) {
            throw new IllegalArgumentException(
                    "Invalid password length configuration"
            );
        }

        validateDuration(
                accessTokenExpiration,
                "Access token expiration"
        );

        validateDuration(
                refreshTokenExpiration,
                "Refresh token expiration"
        );

        validateDuration(
                otpExpiration,
                "OTP expiration"
        );

        validateDuration(
                otpResendCooldown,
                "OTP resend cooldown"
        );

        validateDuration(
                emailVerificationExpiration,
                "Email verification expiration"
        );

        validateDuration(
                passwordResetExpiration,
                "Password reset expiration"
        );

        validateDuration(
                loginAttemptWindow,
                "Login attempt window"
        );

        if (refreshTokenExpiration.compareTo(
                accessTokenExpiration) <= 0) {

            throw new IllegalArgumentException(
                    "Refresh token expiration must be greater "
                            + "than access token expiration"
            );
        }
    }

    private static void validateDuration(
            Duration duration,
            String fieldName
    ) {

        if (duration == null
                || duration.isZero()
                || duration.isNegative()) {

            throw new IllegalArgumentException(
                    fieldName + " must be positive"
            );
        }
    }
}
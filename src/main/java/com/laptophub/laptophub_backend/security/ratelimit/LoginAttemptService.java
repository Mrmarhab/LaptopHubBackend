package com.laptophub.laptophub_backend.security.ratelimit;

import com.laptophub.laptophub_backend.enums.ErrorCode;

import com.laptophub.laptophub_backend.exception.RateLimitExceededException;

import com.laptophub.laptophub_backend.security.config.SecurityProperties;

import com.laptophub.laptophub_backend.util.TokenUtils;

import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Objects;

@Service
public class LoginAttemptService {

    private final RateLimitService rateLimitService;

    private final RateLimitPolicy loginPolicy;

    public LoginAttemptService(

            RateLimitService rateLimitService,

            SecurityProperties securityProperties

    ) {

        this.rateLimitService =
                rateLimitService;

        this.loginPolicy =
                new RateLimitPolicy(

                        securityProperties.loginMaxAttempts(),

                        securityProperties.loginAttemptWindow()
                );
    }

    // ================================================
    // RESERVE LOGIN ATTEMPT
    // ================================================

    public void reserveAttempt(String email) {

        RateLimitDecision decision =
                rateLimitService.tryConsume(

                        buildKey(email),

                        loginPolicy
                );

        if (!decision.allowed()) {

            throw new RateLimitExceededException(

                    ErrorCode.LOGIN_ATTEMPT_LIMIT_EXCEEDED,

                    "Too many login attempts. Please try again later.",

                    decision.retryAfterSeconds()
            );
        }
    }

    // ================================================
    // RESET AFTER SUCCESSFUL AUTHENTICATION
    // ================================================

    public void recordSuccessfulLogin(String email) {

        rateLimitService.reset(
                buildKey(email)
        );
    }

    // ================================================
    // NORMALIZED ACCOUNT IDENTIFIER
    // ================================================

    private String buildKey(String email) {

        String normalizedEmail =
                Objects.requireNonNull(email)

                        .strip()

                        .toLowerCase(Locale.ROOT);

        return "login:account:"
                + TokenUtils.hashToken(
                normalizedEmail
        );
    }
}
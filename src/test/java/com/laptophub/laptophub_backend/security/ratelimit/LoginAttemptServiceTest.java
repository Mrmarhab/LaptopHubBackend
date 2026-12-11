package com.laptophub.laptophub_backend.security.ratelimit;

import com.laptophub.laptophub_backend.exception.RateLimitExceededException;

import com.laptophub.laptophub_backend.security.config.SecurityProperties;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LoginAttemptServiceTest {

    private LoginAttemptService service;

    private Clock clock;

    private Instant now;

    private static final String EMAIL =
            "customer@example.com";

    @BeforeEach
    void setUp() {

        now = Instant.parse(
                "2026-12-11T00:00:00Z"
        );

        clock = mock(Clock.class);

        when(clock.instant())
                .thenReturn(now);

        SecurityProperties properties =
                mock(SecurityProperties.class);

        when(properties.loginMaxAttempts())
                .thenReturn(5);

        when(properties.loginAttemptWindow())
                .thenReturn(
                        Duration.ofMinutes(15)
                );

        RateLimitService rateLimitService =
                new RateLimitService(
                        10000,
                        clock
                );

        service = new LoginAttemptService(
                rateLimitService,
                properties
        );
    }

    @Test
    void shouldAllowFirstLoginAttempt() {

        assertDoesNotThrow(
                () -> service.reserveAttempt(EMAIL)
        );
    }

    @Test
    void shouldRejectSixthAttempt() {

        for (int i = 0; i < 5; i++) {

            service.reserveAttempt(EMAIL);
        }

        RateLimitExceededException exception =
                assertThrows(

                        RateLimitExceededException.class,

                        () -> service.reserveAttempt(EMAIL)
                );

        assertEquals(
                900,
                exception.getRetryAfterSeconds()
        );
    }

    @Test
    void shouldResetAfterSuccessfulLogin() {

        for (int i = 0; i < 5; i++) {

            service.reserveAttempt(EMAIL);
        }

        service.recordSuccessfulLogin(EMAIL);

        assertDoesNotThrow(
                () -> service.reserveAttempt(EMAIL)
        );
    }

    @Test
    void shouldNormalizeEmail() {

        for (int i = 0; i < 5; i++) {

            service.reserveAttempt(
                    "CUSTOMER@EXAMPLE.COM"
            );
        }

        assertThrows(

                RateLimitExceededException.class,

                () -> service.reserveAttempt(
                        " customer@example.com "
                )
        );
    }

    @Test
    void shouldAllowDifferentAccount() {

        for (int i = 0; i < 5; i++) {

            service.reserveAttempt(EMAIL);
        }

        assertDoesNotThrow(
                () -> service.reserveAttempt(
                        "another@example.com"
                )
        );
    }

    @Test
    void shouldAllowAfterAttemptWindowExpires() {

        for (int i = 0; i < 5; i++) {

            service.reserveAttempt(EMAIL);
        }

        when(clock.instant())
                .thenReturn(
                        now.plusSeconds(900)
                );

        assertDoesNotThrow(
                () -> service.reserveAttempt(EMAIL)
        );
    }
}
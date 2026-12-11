package com.laptophub.laptophub_backend.security.ratelimit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RateLimitServiceTest {

    private RateLimitService service;

    private Clock clock;

    private Instant now;

    private RateLimitPolicy policy;

    @BeforeEach
    void setUp() {

        now = Instant.parse(
                "2026-12-11T00:00:00Z"
        );

        clock = mock(Clock.class);

        when(clock.instant())
                .thenReturn(now);

        service = new RateLimitService(
                10000,
                clock
        );

        policy = new RateLimitPolicy(
                5,
                Duration.ofMinutes(1)
        );
    }

    @Test
    void shouldAllowFirstRequest() {

        RateLimitDecision decision =
                service.tryConsume(
                        "test",
                        policy
                );

        assertTrue(decision.allowed());

        assertEquals(5, decision.limit());

        assertEquals(4, decision.remaining());
    }

    @Test
    void shouldAllowRequestsUntilLimit() {

        for (int i = 0; i < 5; i++) {

            assertTrue(
                    service.tryConsume(
                            "test",
                            policy
                    ).allowed()
            );
        }
    }

    @Test
    void shouldRejectRequestAfterLimit() {

        for (int i = 0; i < 5; i++) {

            service.tryConsume(
                    "test",
                    policy
            );
        }

        RateLimitDecision decision =
                service.tryConsume(
                        "test",
                        policy
                );

        assertFalse(decision.allowed());

        assertEquals(0, decision.remaining());

        assertEquals(
                60,
                decision.retryAfterSeconds()
        );
    }

    @Test
    void shouldResetAfterWindowExpires() {

        for (int i = 0; i < 5; i++) {

            service.tryConsume(
                    "test",
                    policy
            );
        }

        when(clock.instant())
                .thenReturn(
                        now.plusSeconds(60)
                );

        RateLimitDecision decision =
                service.tryConsume(
                        "test",
                        policy
                );

        assertTrue(decision.allowed());

        assertEquals(4, decision.remaining());
    }

    @Test
    void shouldKeepSeparateCountersForDifferentKeys() {

        for (int i = 0; i < 5; i++) {

            service.tryConsume(
                    "account-a",
                    policy
            );
        }

        assertFalse(
                service.tryConsume(
                        "account-a",
                        policy
                ).allowed()
        );

        assertTrue(
                service.tryConsume(
                        "account-b",
                        policy
                ).allowed()
        );
    }

    @Test
    void shouldResetSpecificCounter() {

        service.tryConsume(
                "test",
                policy
        );

        service.reset("test");

        assertEquals(
                4,
                service.tryConsume(
                        "test",
                        policy
                ).remaining()
        );
    }

    @Test
    void shouldReturnRemainingRetryTime() {

        RateLimitPolicy singleRequest =
                new RateLimitPolicy(
                        1,
                        Duration.ofMinutes(1)
                );

        service.tryConsume(
                "test",
                singleRequest
        );

        when(clock.instant())
                .thenReturn(
                        now.plusSeconds(45)
                );

        RateLimitDecision decision =
                service.tryConsume(
                        "test",
                        singleRequest
                );

        assertFalse(decision.allowed());

        assertEquals(
                15,
                decision.retryAfterSeconds()
        );
    }

    @Test
    void shouldEnforceLimitUnderConcurrentRequests()
            throws Exception {

        var executor =
                Executors.newFixedThreadPool(10);

        try {

            var tasks = IntStream.range(0, 50)

                    .mapToObj(i ->
                            (Callable<Boolean>) () ->
                                    service.tryConsume(
                                            "concurrent",
                                            policy
                                    ).allowed()
                    )

                    .toList();

            var results =
                    executor.invokeAll(
                            tasks,
                            10,
                            TimeUnit.SECONDS
                    );

            int allowed = 0;

            for (var result : results) {

                if (result.get()) {

                    allowed++;
                }
            }

            assertEquals(5, allowed);

        } finally {

            executor.shutdownNow();
        }
    }

    @Test
    void shouldRejectInvalidPolicy() {

        assertThrows(
                IllegalArgumentException.class,

                () -> new RateLimitPolicy(
                        0,
                        Duration.ofMinutes(1)
                )
        );
    }

    @Test
    void shouldRejectInvalidDuration() {

        assertThrows(
                IllegalArgumentException.class,

                () -> new RateLimitPolicy(
                        5,
                        Duration.ZERO
                )
        );
    }

    @Test
    void shouldRejectInvalidCacheSize() {

        assertThrows(
                IllegalArgumentException.class,

                () -> new RateLimitService(

                        0,

                        Clock.fixed(
                                now,
                                ZoneOffset.UTC
                        )
                )
        );
    }
}
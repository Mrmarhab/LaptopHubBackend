package com.laptophub.laptophub_backend.security.ratelimit;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class RateLimitService {

    private final Cache<String, RequestWindow> counters;

    private final Clock clock;

    @Autowired
    public RateLimitService(

            @Value(
                    "${app.security.rate-limit.max-cache-size:100000}"
            )
            long maximumCacheSize

    ) {

        this(maximumCacheSize, Clock.systemUTC());
    }

    public RateLimitService(
            long maximumCacheSize,
            Clock clock
    ) {

        if (maximumCacheSize < 1) {

            throw new IllegalArgumentException(
                    "Cache size must be positive"
            );
        }

        this.clock = Objects.requireNonNull(clock);

        this.counters = Caffeine.newBuilder()

                .maximumSize(maximumCacheSize)

                .expireAfterAccess(
                        Duration.ofHours(24)
                )

                .build();
    }

    // ================================================
    // CHECK AND CONSUME REQUEST
    // ================================================

    public RateLimitDecision tryConsume(

            String key,

            RateLimitPolicy policy

    ) {

        Objects.requireNonNull(key);

        Objects.requireNonNull(policy);

        AtomicReference<RateLimitDecision> decision =
                new AtomicReference<>();

        counters.asMap().compute(key, (ignored, existing) -> {

            Instant now = clock.instant();

            RequestWindow current = existing;

            // Start a new window when necessary.

            if (current == null
                    || !current.expiresAt().isAfter(now)) {

                current = new RequestWindow(
                        0,
                        now.plus(policy.window())
                );
            }

            // Reject when the limit is reached.

            if (current.count() >= policy.maxRequests()) {

                long retryAfter =
                        remainingSeconds(
                                now,
                                current.expiresAt()
                        );

                decision.set(
                        new RateLimitDecision(
                                false,
                                policy.maxRequests(),
                                0,
                                retryAfter
                        )
                );

                return current;
            }

            // Consume one request.

            int updatedCount =
                    current.count() + 1;

            decision.set(
                    new RateLimitDecision(
                            true,
                            policy.maxRequests(),
                            policy.maxRequests() - updatedCount,
                            0
                    )
            );

            return new RequestWindow(
                    updatedCount,
                    current.expiresAt()
            );
        });

        return decision.get();
    }

    // ================================================
    // RESET SPECIFIC COUNTER
    // ================================================

    public void reset(String key) {

        counters.invalidate(key);
    }

    // ================================================
    // RETRY-AFTER CALCULATION
    // ================================================

    private long remainingSeconds(
            Instant now,
            Instant expiresAt
    ) {

        long milliseconds =
                Duration.between(
                        now,
                        expiresAt
                ).toMillis();

        return Math.max(
                1,
                (milliseconds + 999) / 1000
        );
    }

    // ================================================
    // INTERNAL REQUEST WINDOW
    // ================================================

    private record RequestWindow(

            int count,

            Instant expiresAt

    ) {
    }
}
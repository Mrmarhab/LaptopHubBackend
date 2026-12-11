package com.laptophub.laptophub_backend.security.ratelimit;

import java.time.Duration;
import java.util.Objects;

public record RateLimitPolicy(

        int maxRequests,

        Duration window

) {

    public RateLimitPolicy {

        Objects.requireNonNull(window);

        if (maxRequests < 1) {

            throw new IllegalArgumentException(
                    "Maximum requests must be positive"
            );
        }

        if (window.isNegative() || window.isZero()) {

            throw new IllegalArgumentException(
                    "Rate limit window must be positive"
            );
        }

        if (window.compareTo(Duration.ofHours(24)) > 0) {

            throw new IllegalArgumentException(
                    "Rate limit window cannot exceed 24 hours"
            );
        }
    }
}
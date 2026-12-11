package com.laptophub.laptophub_backend.security.ratelimit;

public record RateLimitDecision(

        boolean allowed,

        int limit,

        int remaining,

        long retryAfterSeconds

) {
}
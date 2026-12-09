package com.laptophub.laptophub_backend.health.dto;

import java.time.Instant;

public record HealthResponse(
        String application,
        String status,
        String message,
        Instant timestamp
) {
}
package com.laptophub.laptophub_backend.config;

import org.junit.jupiter.api.Test;
import org.springframework.data.auditing.DateTimeProvider;

import java.time.Instant;
import java.time.temporal.TemporalAccessor;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class JpaAuditingConfigTest {

    private final JpaAuditingConfig config =
            new JpaAuditingConfig();

    @Test
    void shouldProvideCurrentUtcInstant() {

        DateTimeProvider provider =
                config.auditingDateTimeProvider();

        Instant before = Instant.now();

        Optional<TemporalAccessor> result =
                provider.getNow();

        Instant after = Instant.now();

        assertTrue(result.isPresent());

        Instant timestamp = assertInstanceOf(
                Instant.class,
                result.orElseThrow()
        );

        assertTrue(!timestamp.isBefore(before));
        assertTrue(!timestamp.isAfter(after));
    }
}
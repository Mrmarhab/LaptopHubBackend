package com.laptophub.laptophub_backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.data.auditing.DateTimeProvider;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

import java.time.Instant;
import java.util.Optional;

@Configuration(proxyBeanMethods = false)
@EnableJpaAuditing(
        dateTimeProviderRef = "auditingDateTimeProvider",
        modifyOnCreate = true
)
public class JpaAuditingConfig {

    @Bean
    public DateTimeProvider auditingDateTimeProvider() {

        return () -> Optional.of(Instant.now());
    }
}
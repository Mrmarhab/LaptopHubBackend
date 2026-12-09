package com.laptophub.laptophub_backend.health.service;

import com.laptophub.laptophub_backend.health.dto.HealthResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class HealthService {

    private final String applicationName;

    public HealthService(
            @Value("${spring.application.name}")
            String applicationName
    ) {
        this.applicationName = applicationName;
    }

    public HealthResponse checkHealth() {

        return new HealthResponse(
                applicationName,
                "UP",
                "LaptopHub backend is running",
                Instant.now()
        );
    }
}
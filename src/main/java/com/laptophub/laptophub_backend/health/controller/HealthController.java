package com.laptophub.laptophub_backend.health.controller;

import com.laptophub.laptophub_backend.dto.ApiResponse;
import com.laptophub.laptophub_backend.health.dto.HealthResponse;
import com.laptophub.laptophub_backend.health.service.HealthService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/health")
public class HealthController {

    private final HealthService healthService;

    public HealthController(HealthService healthService) {
        this.healthService = healthService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<HealthResponse>> checkHealth() {

        HealthResponse health = healthService.checkHealth();

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Health check successful",
                        health
                )
        );
    }
}
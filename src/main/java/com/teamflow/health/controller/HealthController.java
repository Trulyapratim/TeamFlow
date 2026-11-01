package com.teamflow.health.controller;

import com.teamflow.health.dto.HealthResponse;
import com.teamflow.health.service.HealthService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {

    private final HealthService healthService;

    public HealthController(HealthService healthService) {
        this.healthService = healthService;
    }

    @GetMapping("/api/health")
    public HealthResponse health() {
        return healthService.getHealth();
    }

    @GetMapping("/api/health/message")
    public String healthMessage() {
        return healthService.getHealthMessage();
    }
}
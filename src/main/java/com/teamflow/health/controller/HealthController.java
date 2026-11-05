package com.teamflow.health.controller;

import com.teamflow.health.dto.HealthMessageRequest;
import com.teamflow.health.dto.HealthResponse;
import com.teamflow.health.service.HealthService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import jakarta.validation.Valid;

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
    public HealthResponse healthMessage() {
        return new HealthResponse(
                "UP",
                healthService.getHealthMessage()
        );
    }

    @PostMapping("/api/health/echo")
    public HealthResponse healthMessageRequest(
           @Valid @RequestBody HealthMessageRequest request) {

        return new HealthResponse(
                "UP",
                healthService.echoMessage(request.message())
        );
    }
}
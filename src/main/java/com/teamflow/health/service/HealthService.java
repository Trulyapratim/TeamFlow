package com.teamflow.health.service;

import com.teamflow.health.dto.HealthResponse;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;

@Service
public class HealthService {

    private final HealthMessageProvider healthMessageProvider;

    public HealthService(HealthMessageProvider healthMessageProvider) {
        this.healthMessageProvider = healthMessageProvider;
    }

    @PostConstruct
    public void initialize() {
        System.out.println(
                "PostConstruct: " + healthMessageProvider.getMessage()
        );
    }

    @PreDestroy
    public void cleanup() {
        System.out.println("Bean destroyed");
    }

    public HealthResponse getHealth() {
        return new HealthResponse(
                "UP",
                healthMessageProvider.getMessage()
        );
    }

    public String getHealthMessage() {
        return healthMessageProvider.getMessage();
    }
}
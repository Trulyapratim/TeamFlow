package com.teamflow.health.service;

import org.springframework.stereotype.Component;

@Component
public class HealthMessageProvider {
    public String getMessage(){
        return "TeamFlow is running!";
    }

}

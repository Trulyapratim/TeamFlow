package com.teamflow.health.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record HealthMessageRequest(
       @NotBlank(message = "Message cannot empty")
       @Size(min = 5, message = "Message must contain at least 5 characters")
        String message,
       @NotBlank(message = "Source is required")
        String source
) {

}
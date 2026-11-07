
package com.teamflow.project.dto;

import com.teamflow.project.entity.ProjectStatus;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ProjectCreateRequest(

        @NotBlank(message = "Project name is required")
        String projectName,

        String clientName,

        @NotNull(message = "Start date is required")
        LocalDate startDate,

        @NotNull(message = "Budget is required")
        @DecimalMin(value = "0.00", message = "Budget cannot be negative")
        @Digits(integer = 12, fraction = 2)
        BigDecimal budget,

        @NotNull(message = "Maximum team size is required")
        @Positive(message = "Team size must be greater than zero")
        Integer maxTeamSize,

        @NotNull(message = "Project status is required")
        ProjectStatus status

) {
}

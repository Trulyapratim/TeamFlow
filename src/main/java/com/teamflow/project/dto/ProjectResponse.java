
package com.teamflow.project.dto;

import com.teamflow.project.entity.ProjectStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ProjectResponse(

        Long projectId,
        String projectName,
        String clientName,
        LocalDate startDate,
        BigDecimal budget,
        Integer maxTeamSize,
        ProjectStatus status

) {
}

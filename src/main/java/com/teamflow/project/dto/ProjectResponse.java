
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
        ProjectStatus status, int assignedEmployeeCount, int remainingCapacity, BigDecimal utilizationPercentage

) {

    public ProjectResponse(Long id,String name,String client,LocalDate start,BigDecimal budget,
                           Integer max,ProjectStatus status){
        this(id,name,client,start,budget,max,status,0,max,BigDecimal.ZERO);
    }

    public static ProjectResponse from(com.teamflow.project.entity.Project p){
        int count=p.getEmployees().size();
        int max=p.getMaxTeamSize();
        return new ProjectResponse(p.getId(),p.getProjectName(),p.getClientName(),p.getStartDate(),
            p.getBudget(),max,p.getStatus(),count,max-count,
            BigDecimal.valueOf(count*100L).divide(BigDecimal.valueOf(max),2,java.math.RoundingMode.HALF_UP));
    }
}


package com.teamflow.allocation.dto;

import java.util.List;

public record AllocationConfirmationResponse(
        Long employeeId,
        String employeeName,
        List<AssignedProjectSummary> assignedProjects,
        int assignedCount
) {
    public record AssignedProjectSummary(
            Long projectId,
            String projectName
    ) {}
}

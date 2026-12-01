
package com.teamflow.allocation.dto;

import com.teamflow.project.entity.ProjectStatus;
import java.util.List;

public record AllocationReviewResponse(
        EmployeeSummary employee,
        List<ProjectAllocationReview> projects,
        boolean canConfirm,
        List<String> blockingReasons
) {

    public record EmployeeSummary(
            Long employeeId,
            String name
    ) {}

    public record ProjectAllocationReview(
            Long projectId,
            String projectName,
            ProjectStatus status,
            int currentTeamSize,
            int maxTeamSize,
            int remainingCapacity,
            boolean alreadyAssigned,
            boolean eligible,
            List<String> blockingReasons
    ) {}
}

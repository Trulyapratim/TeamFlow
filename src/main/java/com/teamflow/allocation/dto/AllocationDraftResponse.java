package com.teamflow.allocation.dto;

import java.util.List;

public record AllocationDraftResponse(
        Long employeeId,
        List<Long> projectIds
) {}

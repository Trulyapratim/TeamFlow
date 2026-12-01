
package com.teamflow.allocation.dto;

import com.teamflow.allocation.validation.UniqueProjectIds;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

public record AllocationDraftRequest(

        @NotNull
        @Positive
        Long employeeId,

        // The annotations inside List<...> apply to each individual element, whereas @NotEmpty applies to the list itself.
       // For example, [3, 5, 8] is valid, but [3, -5, 8] is invalid.
        @NotEmpty
        @UniqueProjectIds // This is the constraints created by us and then we used it.
        List<@NotNull @Positive Long> projectIds

) {}

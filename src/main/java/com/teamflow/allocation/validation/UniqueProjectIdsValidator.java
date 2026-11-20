
package com.teamflow.allocation.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.HashSet;
import java.util.List;

public class UniqueProjectIdsValidator
        implements ConstraintValidator<UniqueProjectIds, List<Long>> {

    @Override
    public boolean isValid(
            List<Long> projectIds,
            ConstraintValidatorContext context
    ) {

        if (projectIds == null) {
            return true;
        }

        return new HashSet<>(projectIds).size()
                == projectIds.size();
    }
}

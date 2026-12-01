
package com.teamflow.allocation.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({
        ElementType.FIELD,
        ElementType.PARAMETER,
        ElementType.RECORD_COMPONENT
})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = UniqueProjectIdsValidator.class)
public @interface UniqueProjectIds {

    String message() default
            "Duplicate project IDs are not allowed";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}

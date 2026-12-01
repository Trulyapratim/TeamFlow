package com.teamflow.allocation.dto;

import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

    class AllocationDraftRequestTest {

        @Test
        void shouldValidateDraftRequest() {

            try (var factory =
                         Validation.buildDefaultValidatorFactory()) {

                var validator = factory.getValidator();

                // Valid request
                var valid = new AllocationDraftRequest(
                        9L, List.of(3L, 5L, 8L)
                );

                assertTrue(
                        validator.validate(valid).isEmpty()
                );

                // Invalid employee ID
                var invalidEmployee = new AllocationDraftRequest(
                        -1L, List.of(3L)
                );

                assertFalse(
                        validator.validate(invalidEmployee).isEmpty()
                );

                // Empty project list
                var emptyProjects = new AllocationDraftRequest(
                        9L, List.of()
                );

                assertFalse(
                        validator.validate(emptyProjects).isEmpty()
                );

                // Invalid elements inside the list
                var invalidProjects = new AllocationDraftRequest(
                        9L, Arrays.asList(null, -5L)
                );

                assertFalse(
                        validator.validate(invalidProjects).isEmpty()
                );
            }
        }

        @Test
        void shouldRejectDuplicateProjectIds() {

            try (var factory =
                         Validation.buildDefaultValidatorFactory()) {

                var validator = factory.getValidator();

                var request = new AllocationDraftRequest(
                        9L,
                        List.of(3L, 5L, 3L)
                );

                var violations = validator.validate(request);

                assertEquals(1, violations.size());

                var violation = violations.iterator().next();

                assertEquals(
                        "projectIds",
                        violation.getPropertyPath().toString()
                );

                assertEquals(
                        "Duplicate project IDs are not allowed",
                        violation.getMessage()
                );

            }
        }

        @Test
        void shouldRejectNullEmployeeId() {
            try (var factory = Validation.buildDefaultValidatorFactory()) {
                var validator = factory.getValidator();
                var request = new AllocationDraftRequest(null, List.of(3L, 5L));

                var violations = validator.validate(request);

                assertEquals(1, violations.size());
                assertEquals("employeeId", violations.iterator().next().getPropertyPath().toString());
            }
        }

        @Test
        void shouldRejectNullProjectIds() {
            try (var factory = Validation.buildDefaultValidatorFactory()) {
                var validator = factory.getValidator();
                var request = new AllocationDraftRequest(9L, null);

                var violations = validator.validate(request);

                assertEquals(1, violations.size());
                assertEquals("projectIds", violations.iterator().next().getPropertyPath().toString());
            }
        }
    }


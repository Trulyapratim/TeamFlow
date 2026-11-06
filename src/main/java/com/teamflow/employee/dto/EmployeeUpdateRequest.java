package com.teamflow.employee.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record EmployeeUpdateRequest(
        @NotBlank
        String name,
        @NotBlank(message = "Email is required")
        @Email(message = "Please provide a valid email")
        String email,
        @NotBlank
        String designation,
        @NotNull
        @DecimalMin("0.0")
        @Digits(integer = 10, fraction = 2)
        BigDecimal salary
) {
}

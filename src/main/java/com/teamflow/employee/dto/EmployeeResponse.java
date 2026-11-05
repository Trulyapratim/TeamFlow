package com.teamflow.employee.dto;

import java.math.BigDecimal;

public record EmployeeResponse(
        Long id,
        String name,
        String email,
        String designation,
        BigDecimal salary
) {}
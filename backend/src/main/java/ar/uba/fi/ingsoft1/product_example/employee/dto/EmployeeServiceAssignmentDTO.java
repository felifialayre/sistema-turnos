package ar.uba.fi.ingsoft1.product_example.employee.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;

public record EmployeeServiceAssignmentDTO(
        @NotNull
        List<Long> serviceIds
) {}

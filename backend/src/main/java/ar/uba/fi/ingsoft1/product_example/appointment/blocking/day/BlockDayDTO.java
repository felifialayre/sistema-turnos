package ar.uba.fi.ingsoft1.product_example.appointment.blocking.day;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;

public record BlockDayDTO(
    @NotNull LocalDate date,
    String reason,
    Long employeeId
) {}

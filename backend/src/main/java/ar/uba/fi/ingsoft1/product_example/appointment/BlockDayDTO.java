package ar.uba.fi.ingsoft1.product_example.appointment;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record BlockDayDTO(
    @NotNull LocalDate date,
    String reason
) {}

package ar.uba.fi.ingsoft1.product_example.appointment.booking;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;

public record SlotHoldCreateDTO(
    @NotNull Long catalogServiceId,
    Long employeeId,
    @NotNull LocalDate date,
    @NotNull LocalTime startTime
) {}

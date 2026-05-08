package ar.uba.fi.ingsoft1.product_example.appointment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;

public record AppointmentCreateDTO(
    @NotNull Long catalogServiceId,
    Long employeeId,       // null = assign to provider
    @NotNull LocalDate date,
    @NotNull LocalTime startTime,
    @NotBlank String clientName,
    String clientEmail,
    String clientPhone,
    String internalNote
) {}

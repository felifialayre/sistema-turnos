package ar.uba.fi.ingsoft1.product_example.appointment;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AppointmentCreateDTO(
    @NotNull Long catalogServiceId,
    Long employeeId,
    @NotNull LocalDate date,
    @NotNull LocalTime startTime,
    @NotBlank String clientName,
    String clientLastName,
    String clientEmail,
    String clientPhone,
    String internalNote,
    Long telegramChatId,
    PaymentStatus paymentStatus,
    BigDecimal amountPaid,
    PaymentMethod paymentMethod,
    String holdToken
) {}
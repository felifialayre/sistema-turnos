package ar.uba.fi.ingsoft1.product_example.payment.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * cardCode: APRO (aprobado), OTHE (rechazo genérico), FUND (sin fondos), WALLET (paga con saldo).
 * Si no se proporciona, usa WALLET automáticamente.
 */
public record MockPaymentRequestDTO(
        @NotNull @Positive BigDecimal amount,
        String cardCode,
        Long appointmentId
) {}

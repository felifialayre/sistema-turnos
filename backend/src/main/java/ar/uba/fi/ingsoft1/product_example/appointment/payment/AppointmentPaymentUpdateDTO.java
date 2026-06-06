package ar.uba.fi.ingsoft1.product_example.appointment.payment;

import java.math.BigDecimal;

public record AppointmentPaymentUpdateDTO(
    String paymentStatus,
    BigDecimal amountPaid,
    String paymentMethod
) {}

package ar.uba.fi.ingsoft1.product_example.appointment.payment;

import java.math.BigDecimal;

import ar.uba.fi.ingsoft1.product_example.appointment.PaymentMethod;
import ar.uba.fi.ingsoft1.product_example.appointment.PaymentStatus;

public record AppointmentPaymentUpdateDTO(
    PaymentStatus paymentStatus,
    BigDecimal amountPaid,
    PaymentMethod paymentMethod
) {}

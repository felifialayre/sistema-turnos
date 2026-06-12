package ar.uba.fi.ingsoft1.product_example.payment.dto;

import ar.uba.fi.ingsoft1.product_example.payment.PaymentResultStatus;

public record PaymentResult(PaymentResultStatus status, String message) {}
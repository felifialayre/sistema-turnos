package ar.uba.fi.ingsoft1.product_example.payment.dto;

import ar.uba.fi.ingsoft1.product_example.payment.PaymentResultStatus;
import ar.uba.fi.ingsoft1.product_example.payment.entity.PaymentTransaction;
import java.math.BigDecimal;

public record MockPaymentResponseDTO(
        String externalId,
        PaymentResultStatus status,
        BigDecimal amount,
        String simulatedCard,
        BigDecimal walletBalanceAfter,
        String message
) {
    public static MockPaymentResponseDTO from(PaymentTransaction tx, BigDecimal walletAfter, String message) {
        return new MockPaymentResponseDTO(
                tx.getExternalId(),
                tx.getStatus(),
                tx.getAmount(),
                tx.getSimulatedCard(),
                walletAfter,
                message
        );
    }
}
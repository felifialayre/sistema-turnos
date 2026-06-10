package ar.uba.fi.ingsoft1.product_example.payment.strategy;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Component;
import ar.uba.fi.ingsoft1.product_example.payment.entity.Wallet;
import ar.uba.fi.ingsoft1.product_example.payment.dto.PaymentResult;

@Component
public class MockCardPaymentStrategy implements PaymentStrategy {

    private static final List<String> SUPPORTED_CARDS = List.of("APRO", "OTHE", "FUND");

    @Override
    public boolean supports(String methodCode) {
        return SUPPORTED_CARDS.contains(methodCode.toUpperCase());
    }

    @Override
    public PaymentResult process(BigDecimal amount, Wallet wallet, String methodCode) {
        return switch (methodCode.toUpperCase()) {
            case "APRO" -> new PaymentResult("APPROVED", "Pago aprobado (tarjeta de prueba APRO).");
            case "OTHE" -> new PaymentResult("REJECTED_OTHER", "Pago rechazado por el emisor (tarjeta de prueba OTHE).");
            case "FUND" -> new PaymentResult("REJECTED_INSUFFICIENT_FUNDS", "Pago rechazado: fondos insuficientes (tarjeta de prueba FUND).");
            default -> throw new IllegalStateException("Código de tarjeta no soportado: " + methodCode);
        };
    }
}
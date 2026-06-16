package ar.uba.fi.ingsoft1.product_example.payment.strategy;

import java.math.BigDecimal;
import org.springframework.stereotype.Component;
import ar.uba.fi.ingsoft1.product_example.payment.MockCardCode;
import ar.uba.fi.ingsoft1.product_example.payment.PaymentResultStatus;
import ar.uba.fi.ingsoft1.product_example.payment.entity.Wallet;
import ar.uba.fi.ingsoft1.product_example.payment.dto.PaymentResult;

@Component
public class MockCardPaymentStrategy implements PaymentStrategy {

    @Override
    public boolean supports(String methodCode) {
        return MockCardCode.fromCode(methodCode)
                .filter(code -> code != MockCardCode.WALLET)
                .isPresent();
    }

    @Override
    public PaymentResult process(BigDecimal amount, Wallet wallet, String methodCode) {
        MockCardCode card = MockCardCode.fromCode(methodCode)
                .orElseThrow(() -> new IllegalStateException("Código de tarjeta no soportado: " + methodCode));
        return switch (card) {
            case APRO -> new PaymentResult(PaymentResultStatus.APPROVED, "Pago aprobado (tarjeta de prueba APRO).");
            case OTHE -> new PaymentResult(PaymentResultStatus.REJECTED_OTHER, "Pago rechazado por el emisor (tarjeta de prueba OTHE).");
            case FUND -> new PaymentResult(PaymentResultStatus.REJECTED_INSUFFICIENT_FUNDS, "Pago rechazado: fondos insuficientes (tarjeta de prueba FUND).");
            default -> throw new IllegalStateException("Código de tarjeta no soportado: " + methodCode);
        };
    }
}

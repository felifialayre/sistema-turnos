package ar.uba.fi.ingsoft1.product_example.payment.strategy;

import java.math.BigDecimal;

import org.springframework.stereotype.Component;

import ar.uba.fi.ingsoft1.product_example.appointment.PaymentMethod;
import ar.uba.fi.ingsoft1.product_example.payment.PaymentResultStatus;
import ar.uba.fi.ingsoft1.product_example.payment.dto.PaymentResult;
import ar.uba.fi.ingsoft1.product_example.payment.entity.Wallet;

@Component
public class TransferPaymentStrategy implements PaymentStrategy {

    @Override
    public boolean supports(String methodCode) {
        return PaymentMethod.TRANSFER.name().equals(methodCode);
    }

    @Override
    public PaymentResult process(BigDecimal amount, Wallet wallet, String methodCode) {
        return new PaymentResult(
                PaymentResultStatus.PENDING,
                "Transferencia declarada. Pendiente de confirmación por el prestador.");
    }
}

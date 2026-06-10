package ar.uba.fi.ingsoft1.product_example.payment.strategy;

import java.math.BigDecimal;
import ar.uba.fi.ingsoft1.product_example.payment.entity.Wallet;
import ar.uba.fi.ingsoft1.product_example.payment.dto.PaymentResult;

public interface PaymentStrategy {
    boolean supports(String methodCode);
    PaymentResult process(BigDecimal amount, Wallet wallet, String methodCode);
}
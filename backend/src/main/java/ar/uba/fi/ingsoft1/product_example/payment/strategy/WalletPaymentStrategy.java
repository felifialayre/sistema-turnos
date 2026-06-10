package ar.uba.fi.ingsoft1.product_example.payment.strategy;

import java.math.BigDecimal;
import org.springframework.stereotype.Component;
import ar.uba.fi.ingsoft1.product_example.payment.entity.Wallet;
import ar.uba.fi.ingsoft1.product_example.payment.dto.PaymentResult;

@Component
public class WalletPaymentStrategy implements PaymentStrategy {

    @Override
    public boolean supports(String methodCode) {
        return "WALLET".equalsIgnoreCase(methodCode);
    }

    @Override
    public PaymentResult process(BigDecimal amount, Wallet wallet, String methodCode) {
        if (wallet.getBalance().compareTo(amount) < 0) {
            return new PaymentResult("REJECTED_INSUFFICIENT_FUNDS", "Fondos insuficientes.");
        }
        wallet.setBalance(wallet.getBalance().subtract(amount));
        return new PaymentResult("APPROVED", "Pago aprobado con saldo de billetera.");
    }
}
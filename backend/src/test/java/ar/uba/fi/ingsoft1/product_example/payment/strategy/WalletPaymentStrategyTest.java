package ar.uba.fi.ingsoft1.product_example.payment.strategy;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import ar.uba.fi.ingsoft1.product_example.payment.PaymentResultStatus;
import ar.uba.fi.ingsoft1.product_example.payment.dto.PaymentResult;
import ar.uba.fi.ingsoft1.product_example.payment.entity.Wallet;

class WalletPaymentStrategyTest {

    private final WalletPaymentStrategy strategy = new WalletPaymentStrategy();

    @Test
    void supports_isTrueOnlyForWallet() {
        assertTrue(strategy.supports("wallet"));
        assertFalse(strategy.supports("APRO"));
    }

    @Test
    void process_sufficientBalance_approvesAndDebits() {
        Wallet wallet = new Wallet("cliente@test.com", BigDecimal.valueOf(100));

        PaymentResult r = strategy.process(BigDecimal.valueOf(30), wallet, "WALLET");

        assertEquals(PaymentResultStatus.APPROVED, r.status());
        assertEquals(0, wallet.getBalance().compareTo(BigDecimal.valueOf(70)));
    }

    @Test
    void process_insufficientBalance_rejectsAndKeepsBalance() {
        Wallet wallet = new Wallet("cliente@test.com", BigDecimal.valueOf(10));

        PaymentResult r = strategy.process(BigDecimal.valueOf(50), wallet, "WALLET");

        assertEquals(PaymentResultStatus.REJECTED_INSUFFICIENT_FUNDS, r.status());
        assertEquals(0, wallet.getBalance().compareTo(BigDecimal.valueOf(10)));
    }
}

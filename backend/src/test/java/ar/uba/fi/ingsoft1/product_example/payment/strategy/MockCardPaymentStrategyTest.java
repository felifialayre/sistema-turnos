package ar.uba.fi.ingsoft1.product_example.payment.strategy;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import ar.uba.fi.ingsoft1.product_example.payment.PaymentResultStatus;
import ar.uba.fi.ingsoft1.product_example.payment.dto.PaymentResult;

class MockCardPaymentStrategyTest {

    private final MockCardPaymentStrategy strategy = new MockCardPaymentStrategy();

    @Test
    void supports_isTrueForKnownCardsCaseInsensitive() {
        assertTrue(strategy.supports("apro"));
        assertTrue(strategy.supports("OTHE"));
        assertTrue(strategy.supports("Fund"));
    }

    @Test
    void supports_isFalseForOtherCodes() {
        assertFalse(strategy.supports("WALLET"));
    }

    @Test
    void process_approvesAproCard() {
        PaymentResult r = strategy.process(BigDecimal.TEN, null, "APRO");
        assertEquals(PaymentResultStatus.APPROVED, r.status());
    }

    @Test
    void process_rejectsOtheCard() {
        PaymentResult r = strategy.process(BigDecimal.TEN, null, "OTHE");
        assertEquals(PaymentResultStatus.REJECTED_OTHER, r.status());
    }

    @Test
    void process_rejectsFundCardForInsufficientFunds() {
        PaymentResult r = strategy.process(BigDecimal.TEN, null, "FUND");
        assertEquals(PaymentResultStatus.REJECTED_INSUFFICIENT_FUNDS, r.status());
    }

    @Test
    void process_unsupportedCode_throwsIllegalState() {
        assertThrows(IllegalStateException.class, () -> strategy.process(BigDecimal.TEN, null, "WALLET"));
    }
}

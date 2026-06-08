package ar.uba.fi.ingsoft1.product_example.payment.strategy;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class PaymentStrategyFactoryTest {

    private final PaymentStrategyFactory factory = new PaymentStrategyFactory(
            List.of(new MockCardPaymentStrategy(), new WalletPaymentStrategy()));

    @Test
    void getStrategy_returnsCardStrategyForCardCodes() {
        assertInstanceOf(MockCardPaymentStrategy.class, factory.getStrategy("APRO"));
    }

    @Test
    void getStrategy_returnsWalletStrategyForWallet() {
        assertInstanceOf(WalletPaymentStrategy.class, factory.getStrategy("WALLET"));
    }

    @Test
    void getStrategy_unknownCode_throws400() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> factory.getStrategy("NOPE"));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }
}

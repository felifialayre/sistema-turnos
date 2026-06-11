package ar.uba.fi.ingsoft1.product_example.payment;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.uba.fi.ingsoft1.product_example.payment.service.PaymentService;
import ar.uba.fi.ingsoft1.product_example.payment.service.WalletService;
import ar.uba.fi.ingsoft1.product_example.payment.dto.MockPaymentRequestDTO;
import ar.uba.fi.ingsoft1.product_example.payment.dto.MockPaymentResponseDTO;
import ar.uba.fi.ingsoft1.product_example.payment.dto.PaymentResult;
import ar.uba.fi.ingsoft1.product_example.payment.entity.PaymentTransaction;
import ar.uba.fi.ingsoft1.product_example.payment.entity.Wallet;
import ar.uba.fi.ingsoft1.product_example.payment.repository.PaymentTransactionRepository;
import ar.uba.fi.ingsoft1.product_example.payment.strategy.PaymentStrategy;
import ar.uba.fi.ingsoft1.product_example.payment.strategy.PaymentStrategyFactory;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock private WalletService walletService;
    @Mock private PaymentTransactionRepository txRepository;
    @Mock private PaymentStrategyFactory strategyFactory;
    @Mock private PaymentStrategy mockStrategy;

    @InjectMocks private PaymentService paymentService;

    private static final String EMAIL = "ana@mail.com";

    @BeforeEach
    void setup() {
        lenient().when(txRepository.save(any(PaymentTransaction.class)))
                .thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void processPayment_delegatesToStrategyAndSavesTransaction() {
        Wallet w = new Wallet(EMAIL, new BigDecimal("1000"));
        MockPaymentRequestDTO req = new MockPaymentRequestDTO(new BigDecimal("500"), "APRO", 42L);

        when(walletService.getOrCreateWallet(EMAIL)).thenReturn(w);
        when(strategyFactory.getStrategy("APRO")).thenReturn(mockStrategy);
        when(mockStrategy.process(any(), any(), eq("APRO")))
                .thenReturn(new PaymentResult(PaymentResultStatus.APPROVED, "Mock OK"));

        MockPaymentResponseDTO res = paymentService.processPayment(EMAIL, req);

        assertEquals(PaymentResultStatus.APPROVED, res.status());
        assertEquals(new BigDecimal("500"), res.amount());
        assertEquals("APRO", res.simulatedCard());
        assertEquals("Mock OK", res.message());

        ArgumentCaptor<PaymentTransaction> captor = ArgumentCaptor.forClass(PaymentTransaction.class);
        verify(txRepository).save(captor.capture());
        PaymentTransaction saved = captor.getValue();
        
        assertEquals(EMAIL, saved.getPayerEmail());
        assertEquals(PaymentResultStatus.APPROVED, saved.getStatus());
        assertEquals(42L, saved.getAppointmentId());
        assertTrue(saved.getExternalId().startsWith("MOCK-"));
        verify(walletService).save(w);
    }
}
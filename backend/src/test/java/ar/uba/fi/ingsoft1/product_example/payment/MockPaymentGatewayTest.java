package ar.uba.fi.ingsoft1.product_example.payment;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.payment.dto.MockPaymentRequestDTO;
import ar.uba.fi.ingsoft1.product_example.payment.dto.MockPaymentResponseDTO;

@ExtendWith(MockitoExtension.class)
class MockPaymentGatewayTest {

    @Mock private WalletRepository walletRepository;
    @Mock private PaymentTransactionRepository txRepository;

    @InjectMocks private MockPaymentGateway gateway;

    private static final String EMAIL = "ana@mail.com";

    @BeforeEach
    void resetMocks() {
        lenient().when(txRepository.save(org.mockito.ArgumentMatchers.any(PaymentTransaction.class)))
                .thenAnswer(i -> i.getArgument(0));
    }

    private Wallet existingWallet(BigDecimal balance) {
        Wallet w = new Wallet(EMAIL, balance);
        lenient().when(walletRepository.findByEmail(EMAIL)).thenReturn(Optional.of(w));
        return w;
    }

    @Test
    void charge_APRO_returnsApprovedTransactionAndPersistsIt() {
        existingWallet(new BigDecimal("0"));
        MockPaymentRequestDTO req = new MockPaymentRequestDTO(new BigDecimal("500"), "APRO", 42L);

        MockPaymentResponseDTO res = gateway.charge(EMAIL, req);

        assertEquals("APPROVED", res.status());
        assertEquals(new BigDecimal("500"), res.amount());
        assertEquals("APRO", res.simulatedCard());
        assertTrue(res.message().toLowerCase().contains("aprobado"));

        ArgumentCaptor<PaymentTransaction> captor = ArgumentCaptor.forClass(PaymentTransaction.class);
        verify(txRepository).save(captor.capture());
        PaymentTransaction saved = captor.getValue();
        assertEquals(EMAIL, saved.getPayerEmail());
        assertEquals("APPROVED", saved.getStatus());
        assertEquals(42L, saved.getAppointmentId());
        assertTrue(saved.getExternalId().startsWith("MOCK-"));
    }

    @Test
    void charge_OTHE_returnsRejectedOtherWithoutChangingWalletBalance() {
        Wallet w = existingWallet(new BigDecimal("1000"));
        MockPaymentRequestDTO req = new MockPaymentRequestDTO(new BigDecimal("500"), "OTHE", null);

        MockPaymentResponseDTO res = gateway.charge(EMAIL, req);

        assertEquals("REJECTED_OTHER", res.status());
        assertEquals(new BigDecimal("1000"), w.getBalance());
        assertEquals(new BigDecimal("1000"), res.walletBalanceAfter());
        assertTrue(res.message().toLowerCase().contains("rechazado"));
    }

    @Test
    void charge_FUND_returnsInsufficientFundsAndDoesNotTouchWallet() {
        Wallet w = existingWallet(new BigDecimal("5000"));
        MockPaymentRequestDTO req = new MockPaymentRequestDTO(new BigDecimal("100"), "FUND", null);

        MockPaymentResponseDTO res = gateway.charge(EMAIL, req);

        assertEquals("REJECTED_INSUFFICIENT_FUNDS", res.status());
        assertEquals(new BigDecimal("5000"), w.getBalance());
        verify(walletRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void charge_WALLET_withSufficientBalance_approvesAndSubtractsAmount() {
        Wallet w = existingWallet(new BigDecimal("1500"));
        MockPaymentRequestDTO req = new MockPaymentRequestDTO(new BigDecimal("500"), "WALLET", 99L);

        MockPaymentResponseDTO res = gateway.charge(EMAIL, req);

        assertEquals("APPROVED", res.status());
        assertEquals(new BigDecimal("1000"), w.getBalance());
        assertEquals(new BigDecimal("1000"), res.walletBalanceAfter());
        verify(walletRepository).save(w);
    }

    @Test
    void charge_WALLET_withInsufficientBalance_rejectsAndPreservesBalance() {
        Wallet w = existingWallet(new BigDecimal("100"));
        MockPaymentRequestDTO req = new MockPaymentRequestDTO(new BigDecimal("500"), "WALLET", null);

        MockPaymentResponseDTO res = gateway.charge(EMAIL, req);

        assertEquals("REJECTED_INSUFFICIENT_FUNDS", res.status());
        assertEquals(new BigDecimal("100"), w.getBalance());
        verify(walletRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void charge_nullCardCode_defaultsToWallet() {
        Wallet w = existingWallet(new BigDecimal("1500"));
        MockPaymentRequestDTO req = new MockPaymentRequestDTO(new BigDecimal("300"), null, null);

        MockPaymentResponseDTO res = gateway.charge(EMAIL, req);

        assertEquals("APPROVED", res.status());
        assertEquals(new BigDecimal("1200"), w.getBalance());
    }

    @Test
    void charge_blankCardCode_defaultsToWallet() {
        Wallet w = existingWallet(new BigDecimal("1500"));
        MockPaymentRequestDTO req = new MockPaymentRequestDTO(new BigDecimal("200"), "   ", null);

        MockPaymentResponseDTO res = gateway.charge(EMAIL, req);

        assertEquals("APPROVED", res.status());
        assertEquals(new BigDecimal("1300"), w.getBalance());
    }

    @Test
    void charge_lowercaseCardCode_isNormalizedToUpper() {
        existingWallet(new BigDecimal("0"));
        MockPaymentRequestDTO req = new MockPaymentRequestDTO(new BigDecimal("500"), "apro", null);

        MockPaymentResponseDTO res = gateway.charge(EMAIL, req);

        assertEquals("APPROVED", res.status());
    }

    @Test
    void charge_invalidCardCode_throws400() {
        existingWallet(new BigDecimal("0"));
        MockPaymentRequestDTO req = new MockPaymentRequestDTO(new BigDecimal("500"), "XXXX", null);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> gateway.charge(EMAIL, req));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("APRO"));
    }

    @Test
    void charge_walletDoesNotExist_createsItWithZeroBalance() {
        when(walletRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());
        when(walletRepository.save(org.mockito.ArgumentMatchers.any(Wallet.class)))
                .thenAnswer(i -> i.getArgument(0));
        MockPaymentRequestDTO req = new MockPaymentRequestDTO(new BigDecimal("100"), "APRO", null);

        gateway.charge(EMAIL, req);

        ArgumentCaptor<Wallet> captor = ArgumentCaptor.forClass(Wallet.class);
        verify(walletRepository).save(captor.capture());
        assertEquals(EMAIL, captor.getValue().getEmail());
        assertEquals(BigDecimal.ZERO, captor.getValue().getBalance());
    }

    @Test
    void getOrCreateWallet_returnsExistingWalletWhenPresent() {
        Wallet existing = existingWallet(new BigDecimal("800"));

        Wallet result = gateway.getOrCreateWallet(EMAIL);

        assertEquals(existing, result);
        verify(walletRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void getOrCreateWallet_createsNewWhenNotFound() {
        when(walletRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());
        when(walletRepository.save(org.mockito.ArgumentMatchers.any(Wallet.class)))
                .thenAnswer(i -> i.getArgument(0));

        Wallet result = gateway.getOrCreateWallet(EMAIL);

        assertEquals(EMAIL, result.getEmail());
        assertEquals(BigDecimal.ZERO, result.getBalance());
    }

    @Test
    void topUp_addsAmountToExistingBalance() {
        Wallet w = existingWallet(new BigDecimal("200"));
        when(walletRepository.save(w)).thenReturn(w);

        Wallet result = gateway.topUp(EMAIL, new BigDecimal("500"));

        assertEquals(new BigDecimal("700"), result.getBalance());
    }

    @Test
    void topUp_onMissingWallet_createsItAndAddsAmount() {
        when(walletRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());
        when(walletRepository.save(org.mockito.ArgumentMatchers.any(Wallet.class)))
                .thenAnswer(i -> i.getArgument(0));

        Wallet result = gateway.topUp(EMAIL, new BigDecimal("250"));

        assertEquals(new BigDecimal("250"), result.getBalance());
    }
}

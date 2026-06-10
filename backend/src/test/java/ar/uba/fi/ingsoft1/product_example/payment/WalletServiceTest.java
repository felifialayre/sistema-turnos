package ar.uba.fi.ingsoft1.product_example.payment;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.uba.fi.ingsoft1.product_example.payment.service.WalletService;
import ar.uba.fi.ingsoft1.product_example.payment.entity.Wallet;
import ar.uba.fi.ingsoft1.product_example.payment.repository.WalletRepository;

@ExtendWith(MockitoExtension.class)
class WalletServiceTest {

    @Mock private WalletRepository walletRepository;
    @InjectMocks private WalletService walletService;

    private static final String EMAIL = "test@mail.com";

    @Test
    void getOrCreateWallet_returnsExistingWallet() {
        Wallet w = new Wallet(EMAIL, new BigDecimal("200"));
        when(walletRepository.findByEmail(EMAIL)).thenReturn(Optional.of(w));

        Wallet result = walletService.getOrCreateWallet(EMAIL);
        assertEquals(new BigDecimal("200"), result.getBalance());
        verify(walletRepository, never()).save(any());
    }

    @Test
    void getOrCreateWallet_createsNewWalletIfMissing() {
        when(walletRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());
        when(walletRepository.save(any(Wallet.class))).thenAnswer(i -> i.getArgument(0));

        Wallet result = walletService.getOrCreateWallet(EMAIL);
        assertEquals(BigDecimal.ZERO, result.getBalance());
        verify(walletRepository).save(any(Wallet.class));
    }

    @Test
    void topUp_addsAmountToWallet() {
        Wallet w = new Wallet(EMAIL, new BigDecimal("100"));
        when(walletRepository.findByEmail(EMAIL)).thenReturn(Optional.of(w));
        when(walletRepository.save(w)).thenReturn(w);

        Wallet result = walletService.topUp(EMAIL, new BigDecimal("500"));
        assertEquals(new BigDecimal("600"), result.getBalance());
    }
}
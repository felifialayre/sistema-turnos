package ar.uba.fi.ingsoft1.product_example.payment.service;

import java.math.BigDecimal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ar.uba.fi.ingsoft1.product_example.payment.entity.Wallet;
import ar.uba.fi.ingsoft1.product_example.payment.repository.WalletRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class WalletService {

    private final WalletRepository walletRepository;

    @Transactional
    public Wallet getOrCreateWallet(String email) {
        return walletRepository.findByEmail(email)
                .orElseGet(() -> walletRepository.save(new Wallet(email, BigDecimal.ZERO)));
    }

    @Transactional
    public Wallet topUp(String email, BigDecimal amount) {
        Wallet w = getOrCreateWallet(email);
        w.setBalance(w.getBalance().add(amount));
        return walletRepository.save(w);
    }

    @Transactional
    public Wallet save(Wallet wallet) {
        return walletRepository.save(wallet);
    }
}
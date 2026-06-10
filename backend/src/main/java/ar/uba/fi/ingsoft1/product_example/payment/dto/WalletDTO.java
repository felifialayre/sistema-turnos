package ar.uba.fi.ingsoft1.product_example.payment.dto;

import java.math.BigDecimal;
import ar.uba.fi.ingsoft1.product_example.payment.entity.Wallet;

public record WalletDTO(String email, BigDecimal balance) {
    public static WalletDTO from(Wallet w) {
        return new WalletDTO(w.getEmail(), w.getBalance());
    }
}
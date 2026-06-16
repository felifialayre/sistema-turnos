package ar.uba.fi.ingsoft1.product_example.payment;

import java.util.Optional;

public enum MockCardCode {
    APRO,
    OTHE,
    FUND,
    WALLET;

    public static Optional<MockCardCode> fromCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(MockCardCode.valueOf(code.trim().toUpperCase()));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}

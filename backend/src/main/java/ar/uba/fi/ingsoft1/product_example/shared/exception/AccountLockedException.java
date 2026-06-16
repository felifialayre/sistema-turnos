package ar.uba.fi.ingsoft1.product_example.shared.exception;

public class AccountLockedException extends RuntimeException {
    public AccountLockedException(String message) { super(message); }
}
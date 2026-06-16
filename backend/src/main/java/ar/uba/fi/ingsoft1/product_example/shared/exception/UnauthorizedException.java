package ar.uba.fi.ingsoft1.product_example.shared.exception;

public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String message) { super(message); }
    public UnauthorizedException() { super("No autenticado."); }
}
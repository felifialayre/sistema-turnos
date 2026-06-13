package ar.uba.fi.ingsoft1.product_example.shared.exception;

public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) { super(message); }
    public ForbiddenException() { super("Acceso denegado."); }
}
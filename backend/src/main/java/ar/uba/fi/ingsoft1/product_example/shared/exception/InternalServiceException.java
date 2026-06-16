package ar.uba.fi.ingsoft1.product_example.shared.exception;

public class InternalServiceException extends RuntimeException {
    public InternalServiceException(String message) { super(message); }
}
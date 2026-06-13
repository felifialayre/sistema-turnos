package ar.uba.fi.ingsoft1.product_example.shared.exception;

public class ResourceInUseException extends RuntimeException {
    public ResourceInUseException(String message) {
        super(message);
    }
}
package ar.uba.fi.ingsoft1.product_example.shared.exception;

public class ResourceGoneException extends RuntimeException {
    public ResourceGoneException(String message) { super(message); }
}
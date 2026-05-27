package ar.uba.fi.ingsoft1.product_example.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.common.exception.ItemNotFoundException;

class GlobalControllerExceptionHandlerTest {

    private final GlobalControllerExceptionHandler handler = new GlobalControllerExceptionHandler();

    @Test
    void handleMethodArgumentInvalidReturns400WithMessage() {
        MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
        when(ex.getMessage()).thenReturn("invalid field");

        ResponseEntity<String> response = handler.handleMethodArgumentInvalid(ex);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("invalid field", response.getBody());
    }

    @Test
    void handleItemNotFoundReturns404WithMessage() {
        ItemNotFoundException ex = new ItemNotFoundException("product", 42L);

        ResponseEntity<String> response = handler.handleItemNotFound(ex);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals("Failed to find product with id 42", response.getBody());
    }

    @Test
    void handleAccessDeniedReturns403WithMessage() {
        AccessDeniedException ex = new AccessDeniedException("no access");

        ResponseEntity<String> response = handler.handleAccessDenied(ex);

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertEquals("no access", response.getBody());
    }

    @Test
    void handleResponseStatusExceptionPropagatesStatusAndReason() {
        ResponseStatusException ex = new ResponseStatusException(HttpStatus.CONFLICT, "duplicado");

        ResponseEntity<String> response = handler.handleResponseStatusException(ex);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("duplicado", response.getBody());
    }

    @Test
    void itemNotFoundExceptionMessageIsFormatted() {
        ItemNotFoundException ex = new ItemNotFoundException("user", 7L);
        assertEquals("Failed to find user with id 7", ex.getMessage());
    }
}

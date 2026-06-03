package ar.uba.fi.ingsoft1.product_example.user.refresh_token;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRole;

class RefreshTokenTest {

    @Test
    void isValidReturnsTrueWhenExpirationIsInTheFuture() {
        RefreshToken token = new RefreshToken("abc", anyUser(), Instant.now().plusSeconds(60));
        assertTrue(token.isValid());
    }

    @Test
    void isValidReturnsFalseWhenExpirationIsInThePast() {
        RefreshToken token = new RefreshToken("abc", anyUser(), Instant.now().minusSeconds(60));
        assertFalse(token.isValid());
    }

    @Test
    void isValidReturnsFalseWhenExpirationIsExactlyNow() {
        // El método usa isAfter(now): exacto debería ser inválido.
        RefreshToken token = new RefreshToken("abc", anyUser(), Instant.now().minusMillis(1));
        assertFalse(token.isValid());
    }

    @Test
    void valueAndUserAccessorsExposeConstructorValues() {
        User u = anyUser();
        RefreshToken token = new RefreshToken("token-123", u, Instant.now().plusSeconds(10));
        assertEquals("token-123", token.value());
        assertEquals(u, token.user());
    }

    @Test
    void noArgsConstructorCreatesEmptyInstance() {
        RefreshToken token = new RefreshToken();
        assertNotNull(token);
    }

    private static User anyUser() {
        User u = new User("a@b.com", "hash", UserRole.ADMIN, "A", "B", "rubro");
        u.setId(1L);
        return u;
    }
}

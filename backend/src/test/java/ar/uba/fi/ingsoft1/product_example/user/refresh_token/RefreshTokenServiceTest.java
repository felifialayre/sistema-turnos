package ar.uba.fi.ingsoft1.product_example.user.refresh_token;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRole;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    private static final long EXPIRATION_MS = 60_000L;
    private static final int BYTE_SIZE = 20;

    @Mock private RefreshTokenRepository repository;

    private RefreshTokenService service;
    private User user;

    @BeforeEach
    void setUp() {
        service = new RefreshTokenService(EXPIRATION_MS, BYTE_SIZE, repository);
        user = new User("a@b.com", "hash", UserRole.ADMIN, "A", "B", "rubro");
        user.setId(1L);
    }

    @Test
    void createForSavesAndReturnsTokenWithUser() {
        RefreshToken result = service.createFor(user);

        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(repository).save(captor.capture());
        assertEquals(user, captor.getValue().user());
        assertEquals(user, result.user());
        assertTrue(result.isValid());
    }

    @Test
    void createForGeneratesUniqueValuesAcrossCalls() {
        RefreshToken first = service.createFor(user);
        RefreshToken second = service.createFor(user);
        assertNotEquals(first.value(), second.value());
    }

    @Test
    void findByValueReturnsTokenAndDeletesItWhenValid() {
        RefreshToken stored = new RefreshToken("tok", user, Instant.now().plusSeconds(30));
        when(repository.findById("tok")).thenReturn(Optional.of(stored));

        Optional<RefreshToken> result = service.findByValue("tok");

        assertTrue(result.isPresent());
        verify(repository).delete(stored);
    }

    @Test
    void findByValueDeletesEvenIfExpiredButReturnsEmpty() {
        RefreshToken expired = new RefreshToken("old", user, Instant.now().minusSeconds(30));
        when(repository.findById("old")).thenReturn(Optional.of(expired));

        Optional<RefreshToken> result = service.findByValue("old");

        assertFalse(result.isPresent());
        verify(repository).delete(expired);
    }

    @Test
    void findByValueAbsentInRepositoryReturnsEmptyAndDoesNotDelete() {
        when(repository.findById("missing")).thenReturn(Optional.empty());

        Optional<RefreshToken> result = service.findByValue("missing");

        assertFalse(result.isPresent());
        verify(repository, never()).delete(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void getRandomStringHasExpectedFormat() {
        String value = service.getRandomString();
        // bytes random => base32, no debería ser vacío
        assertTrue(value.length() > 0);
    }

    @Test
    void getExpirationForAddsConfiguredExpiration() {
        Instant reference = Instant.parse("2026-06-01T00:00:00Z");
        Instant computed = service.getExpirationFor(reference);
        assertEquals(reference.plus(EXPIRATION_MS, ChronoUnit.MILLIS), computed);
    }
}

package ar.uba.fi.ingsoft1.product_example.shared;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.repository.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;

@ExtendWith(MockitoExtension.class)
class CurrentUserResolverTest {

    @Mock private UserRepository userRepository;

    private CurrentUserResolver resolver;

    @BeforeEach
    void setUp() {
        resolver = new CurrentUserResolver(userRepository);
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private void setPrincipal(JwtUserDetails details) {
        Authentication auth = mock(Authentication.class);
        lenient().when(auth.getPrincipal()).thenReturn(details);
        SecurityContext ctx = mock(SecurityContext.class);
        lenient().when(ctx.getAuthentication()).thenReturn(auth);
        SecurityContextHolder.setContext(ctx);
    }

    @Test
    void getReturnsUserWhenAuthenticatedAndPresentInRepository() {
        User stored = new User();
        stored.setId(1L);
        stored.setUsername("prestador@test.com");
        setPrincipal(new JwtUserDetails("prestador@test.com", UserRole.ADMIN, "Peluquería", "Pedro"));
        lenient().when(userRepository.findByUsername("prestador@test.com")).thenReturn(Optional.of(stored));

        User result = resolver.getCurrentUser();

        assertSame(stored, result);
    }

    @Test
    void getThrows401WhenUsernameNotFoundInRepository() {
        setPrincipal(new JwtUserDetails("desconocido@test.com", UserRole.ADMIN, "X", "X"));
        lenient().when(userRepository.findByUsername("desconocido@test.com")).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> resolver.getCurrentUser());

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }

    @Test
    void getThrowsWhenNoAuthenticationInContext() {
        SecurityContextHolder.clearContext();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> resolver.getCurrentUser());

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }
}

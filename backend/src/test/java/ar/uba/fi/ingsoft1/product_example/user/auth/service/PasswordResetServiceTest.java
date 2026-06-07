package ar.uba.fi.ingsoft1.product_example.user.auth.service;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.notification.email.EmailService;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;
import ar.uba.fi.ingsoft1.product_example.user.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private JwtService jwtService;
    @Mock private EmailService emailService;
    @Mock private PasswordEncoder passwordEncoder;

    private PasswordResetService service;

    @BeforeEach
    void setUp() {
        service = new PasswordResetService(userRepository, jwtService, emailService, passwordEncoder);
    }

    private User buildUser(UserRole role) {
        User u = new User("juan@test.com", "hash", role);
        u.setNombre("Juan");
        u.setRubro("Rubro");
        u.setFailedAttempts(3);
        u.setLockUntil(java.time.LocalDateTime.now().plusMinutes(5));
        return u;
    }

    @Test
    void requestReset_existingEmailSendsResetEmail() {
        User user = buildUser(UserRole.USER);
        when(userRepository.findByUsername("juan@test.com")).thenReturn(Optional.of(user));
        when(jwtService.createToken(any(JwtUserDetails.class))).thenReturn("TOKEN");

        service.requestReset("juan@test.com");

        verify(emailService).sendPasswordResetEmail(eq("juan@test.com"), eq("TOKEN"), eq(true), eq("Juan"));
    }

    @Test
    void requestReset_unknownEmailDoesNothing() {
        when(userRepository.findByUsername("nope@test.com")).thenReturn(Optional.empty());

        assertDoesNotThrow(() -> service.requestReset("nope@test.com"));

        verifyNoInteractions(emailService);
        verify(jwtService, never()).createToken(any());
    }

    @Test
    void resetPassword_passwordTooShortReturns400() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.resetPassword("any-token", "abc123"));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verifyNoInteractions(jwtService);
    }

    @Test
    void resetPassword_invalidOrExpiredTokenReturns400() {
        when(jwtService.extractVerifiedUserDetails("BAD")).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.resetPassword("BAD", "validPassword123"));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void resetPassword_userNotFoundReturns404() {
        JwtUserDetails details = new JwtUserDetails("juan@test.com", UserRole.USER, "", "Juan");
        when(jwtService.extractVerifiedUserDetails("TOK")).thenReturn(Optional.of(details));
        when(userRepository.findByUsername("juan@test.com")).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.resetPassword("TOK", "validPassword123"));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void resetPassword_sameAsCurrentReturns400() {
        User user = buildUser(UserRole.USER);
        JwtUserDetails details = new JwtUserDetails("juan@test.com", UserRole.USER, "", "Juan");
        when(jwtService.extractVerifiedUserDetails("TOK")).thenReturn(Optional.of(details));
        when(userRepository.findByUsername("juan@test.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("validPassword123", "hash")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.resetPassword("TOK", "validPassword123"));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(userRepository, never()).save(any());
    }

    @Test
    void resetPassword_successUpdatesPasswordAndResetsAttempts() {
        User user = buildUser(UserRole.USER);
        JwtUserDetails details = new JwtUserDetails("juan@test.com", UserRole.USER, "", "Juan");
        when(jwtService.extractVerifiedUserDetails("TOK")).thenReturn(Optional.of(details));
        when(userRepository.findByUsername("juan@test.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("validPassword123", "hash")).thenReturn(false);
        when(passwordEncoder.encode("validPassword123")).thenReturn("newHash");

        service.resetPassword("TOK", "validPassword123");

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();
        assertEquals("newHash", saved.getPassword());
        assertEquals(0, saved.getFailedAttempts());
        assertNull(saved.getLockUntil());
    }
}
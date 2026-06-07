package ar.uba.fi.ingsoft1.product_example.user.auth.service;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.user.auth.dto.UserLoginDTO;
import ar.uba.fi.ingsoft1.product_example.user.auth.token.RefreshToken;
import ar.uba.fi.ingsoft1.product_example.user.auth.token.RefreshTokenService;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;
import ar.uba.fi.ingsoft1.product_example.user.repository.UserRepository;

class AuthServiceTest {

    private AuthService authService;
    private UserRepository userRepository;
    private BCryptPasswordEncoder passwordEncoder;
    private RefreshTokenService refreshTokenService;

    private static final String USERNAME = "prestador@mail.com";
    private static final String PASSWORD = "password123";
    private String passwordHash;

    @BeforeEach
    void setup() {
        passwordEncoder = new BCryptPasswordEncoder();
        passwordHash = passwordEncoder.encode(PASSWORD);

        userRepository = mock(UserRepository.class);
        refreshTokenService = mock(RefreshTokenService.class);

        when(userRepository.findByUsername(anyString())).thenReturn(Optional.empty());
        when(userRepository.findByUsername(USERNAME))
                .thenReturn(Optional.of(new User(USERNAME, passwordHash, UserRole.USER)));

        authService = new AuthService(
                userRepository,
                passwordEncoder,
                new JwtService("0".repeat(64), 3_600_000L, 86_400_000L),
                refreshTokenService
        );
    }

    @Test
    void loginWithWrongPasswordIncrementsFailedAttempts() {
        var user = new User(USERNAME, passwordHash, UserRole.USER);
        user.setEnabled(true);
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(user));

        assertThrows(ResponseStatusException.class,
                () -> authService.loginUser(new UserLoginDTO(USERNAME, "wrong")));

        assertEquals(1, user.getFailedAttempts());
    }

    @Test
    void loginLocksAccountAfterFiveFailedAttempts() {
        var user = new User(USERNAME, passwordHash, UserRole.USER);
        user.setEnabled(true);
        user.setFailedAttempts(4);
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(user));

        var ex = assertThrows(ResponseStatusException.class,
                () -> authService.loginUser(new UserLoginDTO(USERNAME, "wrong")));

        assertEquals(HttpStatus.LOCKED, ex.getStatusCode());
        assertNotNull(user.getLockUntil());
    }

    @Test
    void loginWithLockedAccountThrowsLocked() {
        var user = new User(USERNAME, passwordHash, UserRole.USER);
        user.setEnabled(true);
        user.setFailedAttempts(5);
        user.setLockUntil(LocalDateTime.now().plusMinutes(10));
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(user));

        var ex = assertThrows(ResponseStatusException.class,
                () -> authService.loginUser(new UserLoginDTO(USERNAME, PASSWORD)));

        assertEquals(HttpStatus.LOCKED, ex.getStatusCode());
    }

    @Test
    void loginSuccessResetsFailedAttempts() {
        var user = new User(USERNAME, passwordHash, UserRole.USER);
        user.setEnabled(true);
        user.setFailedAttempts(3);
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(user));
        
        RefreshToken mockToken = new RefreshToken("dummy-refresh-token", user, java.time.Instant.now().plusSeconds(3600));
        when(refreshTokenService.createFor(any(User.class))).thenReturn(mockToken);

        authService.loginUser(new UserLoginDTO(USERNAME, PASSWORD));

        assertEquals(0, user.getFailedAttempts());
        assertNull(user.getLockUntil());
    }

    @Test
    void loginWithUnconfirmedAccountThrowsForbidden() {
        var user = new User(USERNAME, passwordHash, UserRole.USER);
        user.setEnabled(false);
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(user));

        var ex = assertThrows(ResponseStatusException.class,
                () -> authService.loginUser(new UserLoginDTO(USERNAME, PASSWORD)));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }
}
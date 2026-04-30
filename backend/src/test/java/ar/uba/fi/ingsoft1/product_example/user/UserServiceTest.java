package ar.uba.fi.ingsoft1.product_example.user;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.notification.EmailService;
import ar.uba.fi.ingsoft1.product_example.user.refresh_token.RefreshTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class UserServiceTest {

    private UserService userService;
    private UserRepository userRepository;
    private BCryptPasswordEncoder passwordEncoder;
    private EmailService emailService;

    private static final String USERNAME = "prestador@mail.com";
    private static final String PASSWORD = "password123";
    private static final String NOMBRE   = "Juan Perez";
    private static final String RUBRO    = "Peluquería";

    private String passwordHash;

    @BeforeEach
    void setup() {
        passwordEncoder = new BCryptPasswordEncoder();
        passwordHash = passwordEncoder.encode(PASSWORD);

        userRepository = mock(UserRepository.class);
        emailService = mock(EmailService.class); // Mock del servicio de mail

        when(userRepository.findByUsername(anyString())).thenReturn(Optional.empty());

        // El usuario de test ya está habilitado (constructor de 3 args pone enabled=true)
        when(userRepository.findByUsername(USERNAME))
                .thenReturn(Optional.of(new User(USERNAME, passwordHash, UserRole.USER, NOMBRE, RUBRO)));

        var key = "0".repeat(64);
        userService = new UserService(
                new JwtService(key, 1L),
                passwordEncoder,
                userRepository,
                new RefreshTokenService(1L, 20, mock()),
                emailService
        );
    }

    // ────────────────────────────────────────────────────────────────────────
    // createUser — Registration
    // ────────────────────────────────────────────────────────────────────────

    @Test
    void registrationSavesUserToDatabase() {
        var dto = new UserCreateDTO("nuevo@mail.com", PASSWORD, NOMBRE, RUBRO, UserRole.USER);
        userService.createUser(dto);
        verify(userRepository).save(any(User.class));
    }

    @Test
    void registrationSendsConfirmationEmail() {
        var dto = new UserCreateDTO("nuevo@mail.com", PASSWORD, NOMBRE, RUBRO, UserRole.USER);
        userService.createUser(dto);
        // Verificamos que el mail fue enviado exactamente una vez
        verify(emailService).sendConfirmationEmail(eq("nuevo@mail.com"), anyString());
    }

    @Test
    void registrationReturnsEmptyBecauseEmailMustBeConfirmed() {
        var dto = new UserCreateDTO("nuevo@mail.com", PASSWORD, NOMBRE, RUBRO, UserRole.USER);
        var result = userService.createUser(dto);
        // El registro ya no devuelve tokens — el usuario debe confirmar primero
        assertTrue(result.isEmpty());
    }

    @Test
    void registrationWithDuplicateEmailThrowsBadRequest() {
        var dto = new UserCreateDTO(USERNAME, PASSWORD, NOMBRE, RUBRO, UserRole.USER);

        var ex = assertThrows(ResponseStatusException.class, () -> userService.createUser(dto));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void registrationWithDuplicateEmailDoesNotSaveToDatabase() {
        var dto = new UserCreateDTO(USERNAME, PASSWORD, NOMBRE, RUBRO, UserRole.USER);
        assertThrows(ResponseStatusException.class, () -> userService.createUser(dto));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void registrationWithDuplicateEmailDoesNotSendEmail() {
        var dto = new UserCreateDTO(USERNAME, PASSWORD, NOMBRE, RUBRO, UserRole.USER);
        assertThrows(ResponseStatusException.class, () -> userService.createUser(dto));
        verify(emailService, never()).sendConfirmationEmail(anyString(), anyString());
    }

    @Test
    void registrationHashesPassword() {
        var dto = new UserCreateDTO("nuevo@mail.com", PASSWORD, NOMBRE, RUBRO, UserRole.USER);
        userService.createUser(dto);

        verify(userRepository).save(argThat(user ->
                !user.getPassword().equals(PASSWORD)
                && passwordEncoder.matches(PASSWORD, user.getPassword())
        ));
    }

    @Test
    void registrationSavesUserWithEnabledFalse() {
        var dto = new UserCreateDTO("nuevo@mail.com", PASSWORD, NOMBRE, RUBRO, UserRole.USER);
        userService.createUser(dto);

        verify(userRepository).save(argThat(user -> !user.isEnabled()));
    }

    // ────────────────────────────────────────────────────────────────────────
    // loginUser — Login
    // ────────────────────────────────────────────────────────────────────────

    @Test
    void loginSuccessReturnsTokens() {
        // El usuario del setup usa el constructor de 3 args → enabled=true
        var result = userService.loginUser(new UserLoginDTO(USERNAME, PASSWORD));
        assertTrue(result.isPresent());
        assertNotNull(result.get().accessToken());
    }

    @Test
    void loginWithUnconfirmedAccountThrowsForbidden() {
        // Usuario creado con el constructor normal (enabled=false)
        var unconfirmed = new User(USERNAME, passwordHash, UserRole.USER, NOMBRE, RUBRO);
        // enabled=false por defecto en ese constructor
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(unconfirmed));

        var ex = assertThrows(ResponseStatusException.class,
                () -> userService.loginUser(new UserLoginDTO(USERNAME, PASSWORD)));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void loginWithWrongPasswordThrowsUnauthorized() {
        var ex = assertThrows(ResponseStatusException.class,
                () -> userService.loginUser(new UserLoginDTO(USERNAME, "wrong_password")));
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }

    @Test
    void loginWithNonExistentEmailThrowsUnauthorized() {
        var ex = assertThrows(ResponseStatusException.class,
                () -> userService.loginUser(new UserLoginDTO("noexiste@mail.com", PASSWORD)));
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }

    @Test
    void loginSuccessResetsFailedAttempts() {
        var user = new User(USERNAME, passwordHash, UserRole.USER);
        user.setFailedAttempts(3);
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(user));

        userService.loginUser(new UserLoginDTO(USERNAME, PASSWORD));

        assertEquals(0, user.getFailedAttempts());
        assertNull(user.getLockUntil());
    }

    @Test
    void loginWithWrongPasswordIncrementsFailedAttempts() {
        var user = new User(USERNAME, passwordHash, UserRole.USER);
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(user));

        assertThrows(ResponseStatusException.class,
                () -> userService.loginUser(new UserLoginDTO(USERNAME, "wrong")));

        assertEquals(1, user.getFailedAttempts());
    }

    @Test
    void loginLocksAccountAfterFiveFailedAttempts() {
        var user = new User(USERNAME, passwordHash, UserRole.USER);
        user.setFailedAttempts(4);
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(user));

        var ex = assertThrows(ResponseStatusException.class,
                () -> userService.loginUser(new UserLoginDTO(USERNAME, "wrong")));

        assertEquals(HttpStatus.LOCKED, ex.getStatusCode());
        assertNotNull(user.getLockUntil());
    }

    @Test
    void loginWithLockedAccountThrowsLocked() {
        var user = new User(USERNAME, passwordHash, UserRole.USER);
        user.setFailedAttempts(5);
        user.setLockUntil(LocalDateTime.now().plusMinutes(10));
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(user));

        var ex = assertThrows(ResponseStatusException.class,
                () -> userService.loginUser(new UserLoginDTO(USERNAME, PASSWORD)));

        assertEquals(HttpStatus.LOCKED, ex.getStatusCode());
    }

    @Test
    void loginWithExpiredLockAllowsAccess() {
        var user = new User(USERNAME, passwordHash, UserRole.USER);
        user.setFailedAttempts(5);
        user.setLockUntil(LocalDateTime.now().minusMinutes(1));
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(user));

        var result = userService.loginUser(new UserLoginDTO(USERNAME, PASSWORD));
        assertTrue(result.isPresent());
    }

    // ────────────────────────────────────────────────────────────────────────
    // loadUserByUsername
    // ────────────────────────────────────────────────────────────────────────

    @Test
    void loadUserByUsernameReturnsCorrectUser() {
        var result = userService.loadUserByUsername(USERNAME);
        assertNotNull(result);
        assertEquals(USERNAME, result.getUsername());
    }

    @Test
    void loadUserByUsernameWithNonExistentEmailThrowsException() {
        assertThrows(Exception.class,
                () -> userService.loadUserByUsername("noexiste@mail.com"));
    }
}

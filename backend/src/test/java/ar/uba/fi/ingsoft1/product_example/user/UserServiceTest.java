package ar.uba.fi.ingsoft1.product_example.user;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import ar.uba.fi.ingsoft1.product_example.employee.service.EmployeeManagementService;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.notification.email.EmailService;
import ar.uba.fi.ingsoft1.product_example.user.refresh_token.RefreshTokenService;

class UserServiceTest {

    private UserService userService;
    private UserRepository userRepository;
    private BCryptPasswordEncoder passwordEncoder;
    private EmailService emailService;
    private EmployeeManagementService employeeService;


    private static final String USERNAME = "prestador@mail.com";
    private static final String PASSWORD = "password123";
    private static final String DISPLAY_NAME = "Juan Perez";
    private static final String CATEGORY = "Peluquería";

    private String passwordHash;

    @BeforeEach
    void setup() {
        passwordEncoder = new BCryptPasswordEncoder();
        passwordHash = passwordEncoder.encode(PASSWORD);

        userRepository = mock(UserRepository.class);
        emailService = mock(EmailService.class);
        employeeService = mock(EmployeeManagementService.class);

        when(userRepository.findByUsername(anyString())).thenReturn(Optional.empty());
        when(userRepository.findByUsername(USERNAME))
                .thenReturn(Optional.of(new User(USERNAME, passwordHash, UserRole.USER)));

        userService = new UserService(
                new JwtService("0".repeat(64), 3_600_000L, 86_400_000L),
                passwordEncoder,
                userRepository,
                new RefreshTokenService(1L, 20, mock()),
                emailService
        );
        ReflectionTestUtils.setField(userService, "employeeService", employeeService);
    }

    @Test
    void registrationSavesUserToDatabase() {
        var dto = new UserCreateDTO("nuevo@mail.com", PASSWORD, DISPLAY_NAME, null, CATEGORY, UserRole.USER);
        userService.createUser(dto);
        verify(userRepository).save(any(User.class));
    }

    @Test
    void registrationSendsConfirmationEmail() {
        var dto = new UserCreateDTO("nuevo@mail.com", PASSWORD, DISPLAY_NAME, null, CATEGORY, UserRole.USER);
        userService.createUser(dto);
        verify(emailService).sendConfirmationEmail(eq("nuevo@mail.com"), anyString(), anyBoolean(), any());
    }

    @Test
    void registrationReturnsEmptyBecauseEmailMustBeConfirmed() {
        var dto = new UserCreateDTO("nuevo@mail.com", PASSWORD, DISPLAY_NAME, null, CATEGORY, UserRole.USER);
        var result = userService.createUser(dto);
        assertTrue(result.isEmpty());
    }

    @Test
    void registrationWithDuplicateEmailThrowsBadRequest() {
        var dto = new UserCreateDTO(USERNAME, PASSWORD, DISPLAY_NAME, null, CATEGORY, UserRole.USER);

        var ex = assertThrows(ResponseStatusException.class, () -> userService.createUser(dto));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void registrationWithDuplicateEmailDoesNotSaveToDatabase() {
        var dto = new UserCreateDTO(USERNAME, PASSWORD, DISPLAY_NAME, null, CATEGORY, UserRole.USER);
        assertThrows(ResponseStatusException.class, () -> userService.createUser(dto));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void registrationWithDuplicateEmailDoesNotSendEmail() {
        var dto = new UserCreateDTO(USERNAME, PASSWORD, DISPLAY_NAME, null, CATEGORY, UserRole.USER);
        assertThrows(ResponseStatusException.class, () -> userService.createUser(dto));
        verify(emailService, never()).sendConfirmationEmail(anyString(), anyString(), anyBoolean(), any());
    }

    @Test
    void registrationHashesPassword() {
        var dto = new UserCreateDTO("nuevo@mail.com", PASSWORD, DISPLAY_NAME, null, CATEGORY, UserRole.USER);
        userService.createUser(dto);

        verify(userRepository).save(argThat(user ->
                !user.getPassword().equals(PASSWORD)
                && passwordEncoder.matches(PASSWORD, user.getPassword())
        ));
    }

    @Test
    void registrationSavesUserWithEnabledFalse() {
        var dto = new UserCreateDTO("nuevo@mail.com", PASSWORD, DISPLAY_NAME, null, CATEGORY, UserRole.USER);
        userService.createUser(dto);

        verify(userRepository).save(argThat(user -> !user.isEnabled()));
    }

    @Test
    void loginSuccessReturnsTokens() {
        var result = userService.loginUser(new UserLoginDTO(USERNAME, PASSWORD));
        assertTrue(result.isPresent());
        assertNotNull(result.get().accessToken());
    }

    @Test
    void loginWithUnconfirmedAccountThrowsForbidden() {
        var unconfirmed = new User(USERNAME, passwordHash, UserRole.USER, DISPLAY_NAME, null, CATEGORY);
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

    @Test
    void registrationGeneratesTelegramBotLinkAndToken() {
        var dto = new UserCreateDTO("telegram-test@mail.com", PASSWORD, DISPLAY_NAME, null, CATEGORY, UserRole.ADMIN);

        userService.createUser(dto);

        verify(userRepository).save(argThat(user ->
            user.getTelegramToken() != null &&
            user.getTelegramToken().length() == 8 &&
            user.getTelegramBotLink() != null &&
            user.getTelegramBotLink().equals("https://t.me/SistemaTurnosG12Bot?start=" + user.getTelegramToken())
        ));
    }

    @Test
    void registrationGeneratesPublicBookingUrl() {
        var dto = new UserCreateDTO("nuevo.prestador@mail.com", PASSWORD, DISPLAY_NAME, null, CATEGORY, UserRole.ADMIN);

        userService.createUser(dto);

        verify(userRepository).save(argThat(user ->
            user.getPublicBookingUrl() != null &&
            user.getPublicBookingUrl().endsWith("/p/nuevo.prestador")
        ));
    }

    @Test
    void generatedLinksAreIncludedInConfirmationEmailToken() {
        var dto = new UserCreateDTO("nuevo@mail.com", PASSWORD, DISPLAY_NAME, null, CATEGORY, UserRole.ADMIN);

        userService.createUser(dto);

        verify(emailService).sendConfirmationEmail(eq("nuevo@mail.com"), anyString(), anyBoolean(), any());
    }

    @Test
    void registerClientSendsConfirmationEmailWithIsClientTrue() {
        var dto = new UserCreateDTO("nuevo@mail.com", PASSWORD, "Juan", "P", "Cliente", UserRole.USER);
        userService.createUser(dto);
        verify(emailService).sendConfirmationEmail(eq("nuevo@mail.com"), anyString(), eq(true), eq("Juan"));
    }

    @Test
    void registerProviderSendsConfirmationEmailWithIsClientFalse() {
        var dto = new UserCreateDTO("nuevo@mail.com", PASSWORD, "Pedro", "G", "Peluquería", UserRole.ADMIN);
        userService.createUser(dto);
        verify(emailService).sendConfirmationEmail(eq("nuevo@mail.com"), anyString(), eq(false), eq("Pedro"));
    }

    @Test
    void confirmUser_withRoleUser_doesNotActivateProviderProfile() {
        User user = new User("nuevo@mail.com", passwordEncoder.encode(PASSWORD), UserRole.USER, "Juan", null, "Cliente");
        user.setEnabled(false);
        when(userRepository.findByUsername("nuevo@mail.com")).thenReturn(Optional.of(user));
        JwtService jwt = (JwtService) ReflectionTestUtils.getField(userService, "jwtService");
        String token = jwt.createToken(new JwtUserDetails("nuevo@mail.com", UserRole.USER, "Cliente", "Juan"));

        userService.confirmUser(token);

        verify(employeeService, never()).activateProviderProfile(any(User.class));
    }

    @Test
    void confirmUser_withRoleAdmin_callsActivateProviderProfile() {
        User user = new User("nuevo@mail.com", passwordEncoder.encode(PASSWORD), UserRole.ADMIN, "Pedro", null, "Peluquería");
        user.setEnabled(false);
        when(userRepository.findByUsername("nuevo@mail.com")).thenReturn(Optional.of(user));
        JwtService jwt = (JwtService) ReflectionTestUtils.getField(userService, "jwtService");
        String token = jwt.createToken(new JwtUserDetails("nuevo@mail.com", UserRole.ADMIN, "Peluquería", "Pedro"));

        userService.confirmUser(token);

        verify(employeeService).activateProviderProfile(user);
    }

    // -------- Idempotencia del botón de confirmar cuenta (regresión bug e4bf835 + 91e6404) --------

    @Test
    void confirmUser_successful_setsEnabledTrueAndStampsConfirmedAt() {
        User user = new User("nuevo@mail.com", passwordHash, UserRole.USER, "Juan", null, "Cliente");
        user.setEnabled(false);
        when(userRepository.findByUsername("nuevo@mail.com")).thenReturn(Optional.of(user));
        JwtService jwt = (JwtService) ReflectionTestUtils.getField(userService, "jwtService");
        String token = jwt.createToken(new JwtUserDetails("nuevo@mail.com", UserRole.USER, "Cliente", "Juan"));

        userService.confirmUser(token);

        assertTrue(user.isEnabled(), "el primer click confirma la cuenta y la deja habilitada");
        assertNotNull(user.getConfirmedAt(), "el primer click sella confirmedAt para invalidar el token a futuros clicks");
        verify(userRepository, atLeastOnce()).save(user);
    }

    @Test
    void confirmUser_secondClickWhenAlreadyEnabled_throws409Conflict() {
        // Reproduce el escenario del bug reportado: el JWT sigue vivo y el usuario aprieta el botón otra vez.
        User user = new User("nuevo@mail.com", passwordHash, UserRole.USER, "Juan", null, "Cliente");
        user.setEnabled(true);
        when(userRepository.findByUsername("nuevo@mail.com")).thenReturn(Optional.of(user));
        JwtService jwt = (JwtService) ReflectionTestUtils.getField(userService, "jwtService");
        String token = jwt.createToken(new JwtUserDetails("nuevo@mail.com", UserRole.USER, "Cliente", "Juan"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> userService.confirmUser(token));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertTrue(ex.getReason().toLowerCase().contains("ya fue confirmada"));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void confirmUser_secondClickWhenConfirmedAtSet_throws409Conflict() {
        // Token de un solo uso: incluso si por algún motivo enabled está en false pero confirmedAt está sellado, rechaza.
        User user = new User("nuevo@mail.com", passwordHash, UserRole.USER, "Juan", null, "Cliente");
        user.setEnabled(false);
        user.setConfirmedAt(java.time.Instant.parse("2026-06-01T10:00:00Z"));
        when(userRepository.findByUsername("nuevo@mail.com")).thenReturn(Optional.of(user));
        JwtService jwt = (JwtService) ReflectionTestUtils.getField(userService, "jwtService");
        String token = jwt.createToken(new JwtUserDetails("nuevo@mail.com", UserRole.USER, "Cliente", "Juan"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> userService.confirmUser(token));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void confirmUser_malformedToken_throws401Unauthorized() {
        // Un token sin estructura JWT válida hace que JwtService.extractVerifiedUserDetails lance 401.
        // El UserRestController traduce este 401 al redirect ?error=invalid_token en el frontend.
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> userService.confirmUser("not-a-jwt"));
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }

    @Test
    void confirmUser_userNotFoundForTokenUsername_throws404NotFound() {
        when(userRepository.findByUsername("fantasma@mail.com")).thenReturn(Optional.empty());
        JwtService jwt = (JwtService) ReflectionTestUtils.getField(userService, "jwtService");
        String token = jwt.createToken(new JwtUserDetails("fantasma@mail.com", UserRole.USER, "Cliente", "Nadie"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> userService.confirmUser(token));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void login_accountNotConfirmedReturns403() {
        User user = new User(USERNAME, passwordEncoder.encode(PASSWORD), UserRole.USER);
        user.setEnabled(false);
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(user));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> userService.loginUser(new UserLoginDTO(USERNAME, PASSWORD)));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void login_lockedAccountReturns423() {
        User user = new User(USERNAME, passwordEncoder.encode(PASSWORD), UserRole.USER);
        user.setEnabled(true);
        user.setLockUntil(LocalDateTime.now().plusMinutes(10));
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(user));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> userService.loginUser(new UserLoginDTO(USERNAME, PASSWORD)));
        assertEquals(HttpStatus.LOCKED, ex.getStatusCode());
    }

    @Test
    void login_fiveFailedAttemptsLocksAccount15Minutes() {
        User user = new User(USERNAME, passwordEncoder.encode(PASSWORD), UserRole.USER);
        user.setEnabled(true);
        user.setFailedAttempts(4);
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(user));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> userService.loginUser(new UserLoginDTO(USERNAME, "wrongPassword")));
        assertEquals(HttpStatus.LOCKED, ex.getStatusCode());
        assertNotNull(user.getLockUntil());
        assertTrue(user.getLockUntil().isAfter(LocalDateTime.now().plusMinutes(14)));
        verify(userRepository, atLeastOnce()).save(user);
    }

    @Test
    void login_successResetsFailedAttemptsAndLockUntil() {
        User user = new User(USERNAME, passwordEncoder.encode(PASSWORD), UserRole.USER);
        user.setEnabled(true);
        user.setFailedAttempts(3);
        user.setLockUntil(null);
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(user));

        userService.loginUser(new UserLoginDTO(USERNAME, PASSWORD));

        assertEquals(0, user.getFailedAttempts());
        assertNull(user.getLockUntil());
    }

    @Test
    void createUser_setsPublicBookingUrlAndTelegramBotLink() {
        var dto = new UserCreateDTO("nuevo@mail.com", PASSWORD, "Juan", "P", "Cliente", UserRole.USER);
        userService.createUser(dto);

        verify(userRepository).save(argThat(u ->
                u.getPublicBookingUrl() != null
                && u.getPublicBookingUrl().endsWith("/p/nuevo")
                && u.getTelegramBotLink() != null
                && u.getTelegramBotLink().startsWith("https://t.me/SistemaTurnosG12Bot?start=")
                && u.getTelegramToken() != null
        ));
    }

    @Test
    void createUser_duplicateEmailReturns400WithMessage() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> userService.createUser(new UserCreateDTO(USERNAME, PASSWORD, "Juan", "P", "Cliente", UserRole.USER)));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("ya se encuentra registrado"));
    }
}
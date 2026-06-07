package ar.uba.fi.ingsoft1.product_example.user.core.service;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
import ar.uba.fi.ingsoft1.product_example.user.auth.token.RefreshTokenService;
import ar.uba.fi.ingsoft1.product_example.user.core.dto.UserCreateDTO;
import ar.uba.fi.ingsoft1.product_example.user.core.service.UserService;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;
import ar.uba.fi.ingsoft1.product_example.user.repository.UserRepository;
import ar.uba.fi.ingsoft1.product_example.payment.repository.WalletRepository;

class UserServiceTest {

    private UserService userService;
    private UserRepository userRepository;
    private BCryptPasswordEncoder passwordEncoder;
    private EmailService emailService;
    private EmployeeManagementService employeeService;
    private WalletRepository walletRepository;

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
        walletRepository = mock(WalletRepository.class);

        when(userRepository.findByUsername(anyString())).thenReturn(Optional.empty());
        when(userRepository.findByUsername(USERNAME))
                .thenReturn(Optional.of(new User(USERNAME, passwordHash, UserRole.USER)));

        userService = new UserService(
                new JwtService("0".repeat(64), 3_600_000L, 86_400_000L),
                passwordEncoder,
                userRepository,
                new RefreshTokenService(1L, 20, mock()),
                emailService,
                "http://localhost:5173",
                walletRepository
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
    void registrationHashesPassword() {
        var dto = new UserCreateDTO("nuevo@mail.com", PASSWORD, DISPLAY_NAME, null, CATEGORY, UserRole.USER);
        userService.createUser(dto);

        verify(userRepository).save(argThat(user ->
                !user.getPassword().equals(PASSWORD)
                && passwordEncoder.matches(PASSWORD, user.getPassword())
        ));
    }

    @Test
    void loadUserByUsernameReturnsCorrectUser() {
        var result = userService.loadUserByUsername(USERNAME);
        assertNotNull(result);
        assertEquals(USERNAME, result.getUsername());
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
    void confirmUser_successful_setsEnabledTrueAndStampsConfirmedAt() {
        User user = new User("nuevo@mail.com", passwordHash, UserRole.USER, "Juan", null, "Cliente");
        user.setEnabled(false);
        when(userRepository.findByUsername("nuevo@mail.com")).thenReturn(Optional.of(user));
        JwtService jwt = (JwtService) ReflectionTestUtils.getField(userService, "jwtService");
        String token = jwt.createToken(new JwtUserDetails("nuevo@mail.com", UserRole.USER, "Cliente", "Juan"));

        userService.confirmUser(token);

        assertTrue(user.isEnabled());
        assertNotNull(user.getConfirmedAt());
        verify(userRepository, atLeastOnce()).save(user);
    }

    @Test
    void confirmUser_secondClickWhenAlreadyEnabled_throws409Conflict() {
        User user = new User("nuevo@mail.com", passwordHash, UserRole.USER, "Juan", null, "Cliente");
        user.setEnabled(true);
        when(userRepository.findByUsername("nuevo@mail.com")).thenReturn(Optional.of(user));
        JwtService jwt = (JwtService) ReflectionTestUtils.getField(userService, "jwtService");
        String token = jwt.createToken(new JwtUserDetails("nuevo@mail.com", UserRole.USER, "Cliente", "Juan"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> userService.confirmUser(token));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(userRepository, never()).save(any(User.class));
    }
}
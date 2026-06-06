package ar.uba.fi.ingsoft1.product_example.user;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.employee.service.EmployeeManagementService;
import ar.uba.fi.ingsoft1.product_example.notification.email.EmailService;
import ar.uba.fi.ingsoft1.product_example.user.refresh_token.RefreshToken;
import ar.uba.fi.ingsoft1.product_example.user.refresh_token.RefreshTokenService;


@Service
@Transactional(noRollbackFor = ResponseStatusException.class)
class UserService implements UserDetailsService {

    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;
    private final RefreshTokenService refreshTokenService;
    private final EmailService emailService;
    private final String frontendUrl;
    @org.springframework.beans.factory.annotation.Autowired
    private ar.uba.fi.ingsoft1.product_example.payment.WalletRepository walletRepository;


    @Lazy
    @Autowired
    private EmployeeManagementService employeeService;

    @Autowired
    UserService(
            JwtService jwtService,
            PasswordEncoder passwordEncoder,
            UserRepository userRepository,
            RefreshTokenService refreshTokenService,
            EmailService emailService,
            @Value("${app.frontend.url}") String frontendUrl
    ) {
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        this.userRepository = userRepository;
        this.refreshTokenService = refreshTokenService;
        this.emailService = emailService;
        this.frontendUrl = frontendUrl;
    }

    UserService(
            JwtService jwtService,
            PasswordEncoder passwordEncoder,
            UserRepository userRepository,
            RefreshTokenService refreshTokenService,
            EmailService emailService
    ) {
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        this.userRepository = userRepository;
        this.refreshTokenService = refreshTokenService;
        this.emailService = emailService;
        this.frontendUrl = "http://localhost:5173"; // mock value for tests
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return userRepository
                .findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Username not found"));
    }

    Optional<TokenDTO> createUser(UserCreateDTO data) {
        if (userRepository.findByUsername(data.username()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El email ya se encuentra registrado.");
        }
        var user = data.asUser(passwordEncoder::encode);
        if (data.role() == null) {
           throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rol inválido.");
        }

        String token = UUID.randomUUID().toString().substring(0, 8);
        user.setTelegramToken(token);
        user.setTelegramBotLink("https://t.me/SistemaTurnosG12Bot?start=" + token);
        user.setPublicBookingUrl(this.frontendUrl + "/p/" + user.getUsername().split("@")[0]);
        
        user.setEnabled(false);
        userRepository.save(user);

        String confirmationToken = jwtService.createConfirmationToken(
                new JwtUserDetails(
                    user.getUsername(),
                    user.getRole(),
                    user.getRubro(),
                    user.getNombre(),
                    user.getTelegramBotLink(),
                    user.getPublicBookingUrl())
        );
        emailService.sendConfirmationEmail(user.getUsername(), confirmationToken, data.role() == UserRole.USER, data.nombre());

        return Optional.empty();
    }

    Optional<TokenDTO> loginUser(UserCredentials data) {
        User user = userRepository.findByUsername(data.username())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales inválidas."));

        if (!user.isEnabled()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Tu cuenta aún no ha sido confirmada. Revisá tu email.");
        }

        if (user.getLockUntil() != null && user.getLockUntil().isAfter(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.LOCKED, "Cuenta bloqueada. Intente de nuevo en 15 minutos.");
        }

        if (!passwordEncoder.matches(data.password(), user.getPassword())) {
            int attempts = user.getFailedAttempts() + 1;
            user.setFailedAttempts(attempts);

            if (attempts >= 5) {
                user.setLockUntil(LocalDateTime.now().plusMinutes(15));
                userRepository.save(user);
                throw new ResponseStatusException(HttpStatus.LOCKED, "Demasiados intentos. Cuenta bloqueada por 15 min.");
            }

            userRepository.save(user);

            if (data.password().length() < 8) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        "La contraseña debe tener al menos 8 caracteres. Intento " + attempts + " de 5.");
            }

            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Clave incorrecta. Intento " + attempts + " de 5.");
        }

        user.setFailedAttempts(0);
        user.setLockUntil(null);
        userRepository.save(user);
        return Optional.of(generateTokens(user));
    }

    TokenDTO confirmUser(String token) {
        JwtUserDetails details = jwtService.extractVerifiedUserDetails(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Token inválido o expirado."));

        User user = userRepository.findByUsername(details.username())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado."));

        // Punto 1 — token de un solo uso:
        // si ya tiene confirmedAt el token fue usado antes, aunque el JWT siga siendo válido
        if (user.getConfirmedAt() != null || user.isEnabled()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La cuenta ya fue confirmada anteriormente.");
        }

        user.setEnabled(true);
        user.setConfirmedAt(java.time.Instant.now()); // invalida el token para usos futuros
        userRepository.save(user);

        try {
            walletRepository.findByEmail(user.getUsername())
                .orElseGet(() -> walletRepository.save(
                    new ar.uba.fi.ingsoft1.product_example.payment.Wallet(
                        user.getUsername(), java.math.BigDecimal.ZERO)));
        } catch (Exception ex) {
            System.err.println("No se pudo crear wallet para " + user.getUsername() + ": " + ex.getMessage());
        }


        if (user.getRole() == UserRole.ADMIN) {
            try {
                employeeService.activateProviderProfile(user);
            } catch (Exception ignored) {}
        }

        return generateTokens(user);
    }

    void resendConfirmation(String email) {
    User user = userRepository.findByUsername(email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "No existe una cuenta con ese email."));

    if (user.isEnabled()) {
        throw new ResponseStatusException(HttpStatus.CONFLICT,
                "La cuenta ya fue confirmada. Podés iniciar sesión directamente.");
    }

    String confirmationToken = jwtService.createConfirmationToken(
            new JwtUserDetails(
                    user.getUsername(),
                    user.getRole(),
                    user.getRubro() != null ? user.getRubro() : "",
                    user.getNombre() != null ? user.getNombre() : "",
                    user.getTelegramBotLink(),
                    user.getPublicBookingUrl()
            ));
    boolean isClient = user.getRole() == UserRole.USER;
    emailService.sendConfirmationEmail(user.getUsername(), confirmationToken, isClient, user.getNombre());
}


    Optional<TokenDTO> refresh(RefreshDTO data) {
        return refreshTokenService.findByValue(data.refreshToken())
                .map(RefreshToken::user)
                .map(this::generateTokens);
    }

    private TokenDTO generateTokens(User user) {
        String fullName = user.getApellido() != null && !user.getApellido().isBlank()
                ? user.getNombre() + " " + user.getApellido()
                : user.getNombre();
        String accessToken = jwtService.createToken(new JwtUserDetails(
                user.getUsername(),
                user.getRole(),
                user.getRubro(),
                fullName,
                user.getTelegramBotLink(),
                user.getPublicBookingUrl()
        ));
        RefreshToken refreshToken = refreshTokenService.createFor(user);
        return new TokenDTO(accessToken, refreshToken.value());
    }
}

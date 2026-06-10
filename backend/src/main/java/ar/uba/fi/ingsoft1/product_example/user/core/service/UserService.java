package ar.uba.fi.ingsoft1.product_example.user.core.service;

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
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;
import ar.uba.fi.ingsoft1.product_example.user.repository.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.core.dto.UserCreateDTO;
import ar.uba.fi.ingsoft1.product_example.user.auth.dto.TokenDTO;
import ar.uba.fi.ingsoft1.product_example.user.auth.token.RefreshTokenService;
import ar.uba.fi.ingsoft1.product_example.payment.repository.WalletRepository;
import ar.uba.fi.ingsoft1.product_example.payment.entity.Wallet;

@Service
@Transactional(noRollbackFor = ResponseStatusException.class)
public class UserService implements UserDetailsService {

    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;
    private final RefreshTokenService refreshTokenService;
    private final EmailService emailService;
    private final String frontendUrl;
    private final WalletRepository walletRepository;

    @Lazy
    @Autowired
    private EmployeeManagementService employeeService;

    @Autowired
    public UserService(
            JwtService jwtService,
            PasswordEncoder passwordEncoder,
            UserRepository userRepository,
            RefreshTokenService refreshTokenService,
            EmailService emailService,
            @Value("${app.frontend.url:http://localhost:5173}") String frontendUrl,
            WalletRepository walletRepository
    ) {
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        this.userRepository = userRepository;
        this.refreshTokenService = refreshTokenService;
        this.emailService = emailService;
        this.frontendUrl = frontendUrl;
        this.walletRepository = walletRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return userRepository
                .findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Username not found"));
    }

    public Optional<TokenDTO> createUser(UserCreateDTO data) {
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

    public TokenDTO confirmUser(String token) {
        JwtUserDetails details = jwtService.extractVerifiedUserDetails(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Token inválido o expirado."));

        User user = userRepository.findByUsername(details.username())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado."));

        if (user.getConfirmedAt() != null || user.isEnabled()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La cuenta ya fue confirmada anteriormente.");
        }

        user.setEnabled(true);
        user.setConfirmedAt(java.time.Instant.now());
        userRepository.save(user);

        try {
            walletRepository.findByEmail(user.getUsername())
                .orElseGet(() -> walletRepository.save(
                    new Wallet(user.getUsername(), java.math.BigDecimal.ZERO)));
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

    public void resendConfirmation(String email) {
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
        var refreshToken = refreshTokenService.createFor(user);
        return new TokenDTO(accessToken, refreshToken.value());
    }
}
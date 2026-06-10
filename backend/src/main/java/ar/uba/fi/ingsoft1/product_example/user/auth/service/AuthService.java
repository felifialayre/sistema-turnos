package ar.uba.fi.ingsoft1.product_example.user.auth.service;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.user.auth.dto.RefreshDTO;
import ar.uba.fi.ingsoft1.product_example.user.auth.dto.TokenDTO;
import ar.uba.fi.ingsoft1.product_example.user.auth.dto.UserCredentials;
import ar.uba.fi.ingsoft1.product_example.user.auth.token.RefreshToken;
import ar.uba.fi.ingsoft1.product_example.user.auth.token.RefreshTokenService;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@Transactional(noRollbackFor = ResponseStatusException.class)
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    public Optional<TokenDTO> loginUser(UserCredentials data) {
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

    public Optional<TokenDTO> refresh(RefreshDTO data) {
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
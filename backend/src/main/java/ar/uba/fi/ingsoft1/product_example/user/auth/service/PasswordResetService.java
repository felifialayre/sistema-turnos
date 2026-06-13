package ar.uba.fi.ingsoft1.product_example.user.auth.service;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.notification.email.EmailService;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;
import ar.uba.fi.ingsoft1.product_example.user.repository.UserRepository;
import ar.uba.fi.ingsoft1.product_example.shared.exception.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PasswordResetService {

    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;

    public PasswordResetService(
            UserRepository userRepository,
            JwtService jwtService,
            EmailService emailService,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.emailService = emailService;
        this.passwordEncoder = passwordEncoder;
    }

    public void requestReset(String email) {
        userRepository.findByUsername(email).ifPresent(user -> {
            String token = jwtService.createToken(new JwtUserDetails(
                    user.getUsername(),
                    user.getRole(),
                    user.getRubro() != null ? user.getRubro() : "",
                    user.getNombre() != null ? user.getNombre() : "",
                    null,
                    null
            ));
            boolean isClient = user.getRole() == UserRole.USER;
            emailService.sendPasswordResetEmail(email, token, isClient, user.getNombre());
        });
    }

    public void resetPassword(String token, String newPassword) {
        if (newPassword == null || newPassword.length() < 8) {
            throw new InvalidDomainException("La contraseña debe tener al menos 8 caracteres.");
        }

        JwtUserDetails details = jwtService.extractVerifiedUserDetails(token)
                .orElseThrow(() -> throw new InvalidDomainException("Token inválido o expirado."));

        User user = userRepository.findByUsername(details.username())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado."));

        if (passwordEncoder.matches(newPassword, user.getPassword())) {
            throw new InvalidDomainException("La nueva contraseña no puede ser igual a la actual.");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setFailedAttempts(0);
        user.setLockUntil(null);
        userRepository.save(user);
    }
}
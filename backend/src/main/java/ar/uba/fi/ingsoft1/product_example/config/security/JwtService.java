package ar.uba.fi.ingsoft1.product_example.config.security;

import java.util.Date;
import java.util.Optional;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

    private final String secret;
    private final Long expiration;
    private final Long confirmationExpiration;

    @Autowired
    public JwtService(
            @Value("${jwt.access.secret}") String secret,
            @Value("${jwt.access.expiration}") Long expiration,
            @Value("${jwt.confirmation.expiration:86400000}") Long confirmationExpiration
    ) {
        this.secret = secret;
        this.expiration = expiration;
        this.confirmationExpiration = confirmationExpiration;
    }

    public String createToken(JwtUserDetails claims) {
        return buildToken(claims, expiration);
    }

    public String createConfirmationToken(JwtUserDetails claims) {
        return buildToken(claims, confirmationExpiration);
    }

    private String buildToken(JwtUserDetails claims, long ttl) {
        return Jwts.builder()
                .subject(claims.username())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + ttl))
                .claim("role", claims.role())
                .claim("category", claims.category())
                .claim("name", claims.name())
                .claim("telegramBotLink", claims.telegramBotLink())
                .claim("publicBookingUrl", claims.publicBookingUrl())
                .signWith(getSigningKey(), Jwts.SIG.HS256)
                .compact();
    }

    public Optional<JwtUserDetails> extractVerifiedUserDetails(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            if (claims.getSubject() instanceof String subject
                    && claims.get("role") instanceof String role
                    && claims.get("category") instanceof String category
                    && claims.get("name") instanceof String name
            ) {
                String telegramBotLink = claims.get("telegramBotLink", String.class);
                String publicBookingUrl = claims.get("publicBookingUrl", String.class);

                return Optional.of(new JwtUserDetails(subject, UserRole.valueOf(role), category, name, telegramBotLink, publicBookingUrl));
            }
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return Optional.empty();
    }

    private SecretKey getSigningKey() {
        byte[] bytes = Decoders.BASE64.decode(secret);
        return Keys.hmacShaKeyFor(bytes);
    }
}

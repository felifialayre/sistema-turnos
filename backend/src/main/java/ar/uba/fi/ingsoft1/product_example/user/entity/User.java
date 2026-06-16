package ar.uba.fi.ingsoft1.product_example.user.entity;

import ar.uba.fi.ingsoft1.product_example.user.auth.dto.UserCredentials;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.time.LocalDateTime;

@Entity(name = "users")
@NoArgsConstructor
@Getter
@Setter
public class User implements UserDetails, UserCredentials {

    @Id
    @GeneratedValue
    private Long id;

    @Column(unique = true, nullable = false)
    private String username;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private UserRole role;

    private String nombre;
    private String apellido;
    private String rubro;

    @Column(length = 150)
    private String nombreLocal;

    @Column(length = 5)
    private String horarioApertura;

    @Column(length = 5)
    private String horarioCierre;

    @Column(length = 20)
    private String diasAtencion;

    @Column(length = 500)
    private String horariosPorDia;

    @Column(unique = true)
    private String telegramToken;

    @Column
    private java.time.Instant confirmedAt;

    private String telegramBotLink;
    private String publicBookingUrl;

    @Column(length = 100)
    private String transferAlias;

    @Column(nullable = false)
    private int failedAttempts = 0;

    private LocalDateTime lockUntil;

    @Column(nullable = false)
    private boolean enabled = false;

    public User(String username, String password, UserRole role, String nombre, String apellido, String rubro) {
        this.username = username;
        this.password = password;
        this.role = role;
        this.nombre = nombre;
        this.apellido = apellido;
        this.rubro = rubro;
        this.enabled = false;
    }

    public User(String username, String password, UserRole role) {
        this.username = username;
        this.password = password;
        this.role = role;
        this.enabled = true;
    }

    @Override
    public String getUsername() {
        return this.username;
    }

    @Override
    public String getPassword() {
        return this.password;
    }

    @Override
    public String username() {
        return this.username;
    }

    @Override
    public String password() {
        return this.password;
    }

    @Override
    public @NonNull Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(role.toStringWithPrefix()));
    }

    @Override
    public boolean isEnabled() {
        return this.enabled;
    }
}
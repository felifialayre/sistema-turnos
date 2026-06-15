package ar.uba.fi.ingsoft1.product_example.config.security;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;
import jakarta.servlet.http.HttpServletResponse;

@Configuration
@EnableWebSecurity(debug = false)
public class SecurityConfig {

    public static final String[] PUBLIC_ENDPOINTS = {"/users", "/sessions", "/public/providers/**", "/appointments/*/transfer-receipt"};

    private final JwtAuthFilter authFilter;

    @Autowired
    SecurityConfig(JwtAuthFilter authFilter) {
        this.authFilter = authFilter;
    }

    @Bean
    AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/error").permitAll()
                        .requestMatchers("/swagger-ui/**").permitAll()
                        .requestMatchers("/v3/api-docs/**").permitAll()
                        .requestMatchers("/actuator/health/**").permitAll()
                        .requestMatchers(PUBLIC_ENDPOINTS).permitAll()
                        .requestMatchers(HttpMethod.GET, "/users/confirm").permitAll()
                        .requestMatchers(HttpMethod.POST, "/users/resend-confirmation").permitAll()
                        .requestMatchers(HttpMethod.POST, "/auth/forgot-password").permitAll()
                        .requestMatchers(HttpMethod.POST, "/auth/reset-password").permitAll()
                        .requestMatchers(HttpMethod.POST, "/brands").hasRole(UserRole.ADMIN.toString())
                        .requestMatchers(HttpMethod.POST, "/products").hasRole(UserRole.ADMIN.toString())
                        .requestMatchers(HttpMethod.DELETE, "/products").hasRole(UserRole.ADMIN.toString())
                        .requestMatchers(HttpMethod.POST, "/catalog-services").hasRole(UserRole.ADMIN.toString())
                        .requestMatchers(HttpMethod.PATCH, "/catalog-services/**").hasRole(UserRole.ADMIN.toString())
                        .requestMatchers(HttpMethod.POST,   "/appointments/blocks").hasRole(UserRole.ADMIN.toString())
                        .requestMatchers(HttpMethod.DELETE, "/appointments/blocks/**").hasRole(UserRole.ADMIN.toString())
                        .requestMatchers(HttpMethod.POST, "/employees").hasRole(UserRole.ADMIN.toString())
                        .requestMatchers(HttpMethod.PATCH, "/employees/**").hasRole(UserRole.ADMIN.toString())
                        .requestMatchers(HttpMethod.DELETE, "/employees/**").hasRole(UserRole.ADMIN.toString())
                        .requestMatchers(HttpMethod.POST, "/appointments").hasRole(UserRole.ADMIN.toString())
                        .requestMatchers("/appointments", "/appointments/**").authenticated()
                        .requestMatchers("/profile", "/profile/**").hasRole(UserRole.ADMIN.toString())
                        .requestMatchers("/client", "/client/**").authenticated()
                        .requestMatchers("/brands/**").authenticated()
                        .requestMatchers("/products/**").authenticated()
                        .requestMatchers("/catalog-services", "/catalog-services/**").authenticated()
                        .requestMatchers("/employees", "/employees/**").hasRole(UserRole.ADMIN.toString())
                        .requestMatchers("/clients", "/clients/**").hasRole(UserRole.ADMIN.toString())
                        .requestMatchers("/notifications", "/notifications/**").hasRole(UserRole.ADMIN.toString())
                        .requestMatchers(HttpMethod.POST, "/payments/mock/charge").permitAll()
                        .requestMatchers(HttpMethod.GET, "/payments/mock/wallet").permitAll()
                        .requestMatchers(HttpMethod.POST, "/payments/mock/wallet/topup").permitAll()
                        .requestMatchers("/payments/mock/**").authenticated()
                        .anyRequest().denyAll())
                .exceptionHandling(ex -> ex
                    .authenticationEntryPoint((request, response, authException) ->
                        response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized"))
                )
                .sessionManagement(sessionManager -> sessionManager
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(authFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    UrlBasedCorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of("*"));
        configuration.setAllowedMethods(List.of("*"));
        configuration.setAllowedHeaders(List.of("*"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}

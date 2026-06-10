package ar.uba.fi.ingsoft1.product_example.user.core.dto;

import ar.uba.fi.ingsoft1.product_example.user.auth.dto.UserCredentials;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;
import jakarta.validation.constraints.NotBlank;
import lombok.NonNull;
import jakarta.validation.constraints.Size;
import java.util.function.Function;

public record UserCreateDTO(
        @NotBlank String username,

        @NotBlank 
        @Size(min = 8, message = "La contraseña debe tener al menos 8 caracteres")
        String password,
        
        @NotBlank String nombre,
        String apellido,
        @NotBlank String rubro,
        @NonNull UserRole role
) implements UserCredentials {
    public User asUser(Function<String, String> encryptPassword) {
        return new User(username, encryptPassword.apply(password), role, nombre, apellido, rubro);
    }
}
package ar.uba.fi.ingsoft1.product_example.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserLoginDTO(
        @NotBlank String username,
        
        @NotBlank 
        @Size(min = 8, message = "La contraseña debe tener al menos 8 caracteres")
        String password
) implements UserCredentials {}

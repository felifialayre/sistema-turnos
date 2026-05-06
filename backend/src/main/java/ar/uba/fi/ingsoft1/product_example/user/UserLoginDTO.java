package ar.uba.fi.ingsoft1.product_example.user;

import jakarta.validation.constraints.NotBlank;

public record UserLoginDTO(
        @NotBlank String username,
        
        @NotBlank 
        @Size(min = 8, message = "La contraseña debe tener al menos 8 caracteres")
        String password
) implements UserCredentials {}

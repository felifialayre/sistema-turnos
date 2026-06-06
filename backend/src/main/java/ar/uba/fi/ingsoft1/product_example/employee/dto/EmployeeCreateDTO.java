package ar.uba.fi.ingsoft1.product_example.employee.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EmployeeCreateDTO(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 100)
        String name,

        @Size(max = 100)
        String lastName,

        @NotBlank(message = "El rol es obligatorio")
        @Size(max = 100)
        String role,

        @Size(max = 120)
        String phone,

        @Email(message = "El email debe ser válido")
        @Size(max = 120)
        String email
) {}

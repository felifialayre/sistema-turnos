package ar.uba.fi.ingsoft1.product_example.employee;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record EmployeeCreateDTO(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 100)
        String name,

        @NotBlank(message = "El rol es obligatorio")
        @Size(max = 100)
        String role,

        @NotBlank(message = "El contacto es obligatorio")
        @EmployeeContact
        @Size(max = 120)
        String contact
) {}

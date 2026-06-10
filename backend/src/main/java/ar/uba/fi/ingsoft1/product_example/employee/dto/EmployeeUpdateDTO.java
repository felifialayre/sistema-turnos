package ar.uba.fi.ingsoft1.product_example.employee.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;

public record EmployeeUpdateDTO(
        @Pattern(regexp = ".*\\S.*", message = "El nombre es obligatorio")
        @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
        String name,

        @Size(max = 100)
        String lastName,

        @Size(max = 100, message = "El rol no puede superar los 100 caracteres")
        String role,

        @Size(max = 120)
        String phone,

        @Email(message = "El email debe ser válido")
        @Size(max = 120)
        String email,

        Boolean active
) {
    public Employee applyTo(Employee employee) {
        if (name != null) employee.setName(name);
        if (lastName != null) employee.setLastName(lastName);
        if (role != null) employee.setRole(role);
        if (phone != null) employee.setPhone(phone);
        if (email != null) employee.setEmail(email);
        if (active != null) employee.setActive(active);
        return employee;
    }
}

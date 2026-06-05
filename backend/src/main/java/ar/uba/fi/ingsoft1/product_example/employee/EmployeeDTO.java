package ar.uba.fi.ingsoft1.product_example.employee;

public record EmployeeDTO(
        long id,
        String name,
        String lastName,
        String role,
        String phone,
        String email,
        Boolean active,
        Boolean providerProfile
) {
    public EmployeeDTO(Employee employee) {
        this(
                employee.getId(),
                employee.getName(),
                employee.getLastName(),
                employee.getRole(),
                employee.getPhone(),
                employee.getEmail(),
                employee.getActive(),
                employee.getProviderProfile()
        );
    }
}

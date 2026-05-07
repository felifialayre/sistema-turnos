package ar.uba.fi.ingsoft1.product_example.employee;

record EmployeeDTO(
        long id,
        String name,
        String role,
        String contact,
        Boolean active
) {
    public EmployeeDTO(Employee employee) {
        this(
                employee.getId(),
                employee.getName(),
                employee.getRole(),
                employee.getContact(),
                employee.getActive()
        );
    }
}

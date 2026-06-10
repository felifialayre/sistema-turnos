package ar.uba.fi.ingsoft1.product_example.employee.dto;

import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;

public record EmployeeAssignedServiceDTO(
        long id,
        String name,
        Integer durationMinutes,
        String price,
        Boolean active
) {
    public EmployeeAssignedServiceDTO(CatalogService service) {
        this(
                service.getId(),
                service.getName(),
                service.getDurationMinutes(),
                service.getPrice().toPlainString(),
                service.getActive()
        );
    }
}

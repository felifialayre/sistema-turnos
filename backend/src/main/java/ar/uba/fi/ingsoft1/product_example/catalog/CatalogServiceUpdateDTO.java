package ar.uba.fi.ingsoft1.product_example.catalog;

import java.math.BigDecimal;

record CatalogServiceUpdateDTO(
        String name,
        Integer durationMinutes,
        BigDecimal price,
        Boolean active
) {
    public CatalogService applyTo(CatalogService service) {
        if (name != null) {
            service.setName(name);
        }
        if (durationMinutes != null) {
            service.setDurationMinutes(durationMinutes);
        }
        if (price != null) {
            service.setPrice(price);
        }
        if (active != null) {
            service.setActive(active);
        }
        return service;
    }
}

package ar.uba.fi.ingsoft1.product_example.catalog;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

record CatalogServiceCreateDTO(
        @NotBlank String name,
        @NotNull @Min(1) Integer durationMinutes,
        @NotNull @DecimalMin(value = "0.00") BigDecimal price
) {
    public CatalogService asCatalogService() {
        return new CatalogService(name, durationMinutes, price);
    }
}

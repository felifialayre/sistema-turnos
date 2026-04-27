package ar.uba.fi.ingsoft1.product_example.catalog;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

record CatalogServiceCreateDTO(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 100)
        String name,

        @NotNull
        @Positive(message = "La duración debe ser mayor a 0") // No acepta 0 ni negativos
        Integer durationMinutes,

        @NotNull
        @Positive(message = "El precio debe ser mayor a 0")
        BigDecimal price
) {}

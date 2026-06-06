package ar.uba.fi.ingsoft1.product_example.catalog.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record CatalogServiceCreateDTO(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 100)
        String name,

        @NotNull
        @Positive(message = "La duración debe ser mayor a 0")
        Integer durationMinutes,

        @NotNull
        @Positive(message = "El precio debe ser mayor a 0")
        BigDecimal price,

        Boolean depositRequired,

        @DecimalMin(value = "1", inclusive = true, message = "El porcentaje de seña debe ser al menos 1")
        @DecimalMax(value = "100", inclusive = true, message = "El porcentaje de seña no puede superar 100")
        BigDecimal depositPercentage,

        Boolean depositRefundable,

        @Min(value = 0, message = "El plazo de cancelación no puede ser negativo")
        @Max(value = 720, message = "El plazo de cancelación no puede superar 720 horas (30 días)")
        Integer cancellationWindowHours
) {
    @AssertTrue(message = "El porcentaje de seña es obligatorio cuando se requiere seña")
    boolean isDepositPercentageProvidedWhenRequired() {
        if (Boolean.TRUE.equals(depositRequired)) {
            return depositPercentage != null;
        }
        return true;
    }
}

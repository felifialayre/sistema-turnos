package ar.uba.fi.ingsoft1.product_example.catalog.dto;

import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record CatalogServiceUpdateDTO(
    @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
    String name,

    @Positive(message = "La duración debe ser mayor a 0")
    Integer durationMinutes,

    @Positive(message = "El precio debe ser mayor a 0")
    BigDecimal price,

    Boolean active,

    Boolean depositRequired,

    @DecimalMin(value = "1", inclusive = true, message = "El porcentaje de seña debe ser al menos 1")
    @DecimalMax(value = "100", inclusive = true, message = "El porcentaje de seña no puede superar 100")
    BigDecimal depositPercentage,

    Boolean depositRefundable,

    @Min(value = 0, message = "El plazo de cancelación no puede ser negativo")
    @Max(value = 720, message = "El plazo de cancelación no puede superar 720 horas (30 días)")
    Integer cancellationWindowHours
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
        if (depositRequired != null) {
            service.setDepositRequired(depositRequired);
            if (!depositRequired) {
                service.setDepositPercentage(null);
                service.setDepositRefundable(null);
            }
        }
        if (depositPercentage != null) {
            service.setDepositPercentage(depositPercentage);
        }
        if (depositRefundable != null) {
            service.setDepositRefundable(depositRefundable);
        }
        if (cancellationWindowHours != null) {
            service.setCancellationWindowHours(cancellationWindowHours);
        }
        return service;
    }
}

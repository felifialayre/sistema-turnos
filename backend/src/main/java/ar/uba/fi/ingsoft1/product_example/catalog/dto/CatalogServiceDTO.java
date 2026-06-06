package ar.uba.fi.ingsoft1.product_example.catalog.dto;

import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import java.math.BigDecimal;
import java.math.RoundingMode;

public record CatalogServiceDTO(
        long id,
        String name,
        Integer durationMinutes,
        String price,
        Boolean active,
        Boolean depositRequired,
        String depositPercentage,
        Boolean depositRefundable,
        String depositAmount,
        Integer cancellationWindowHours
) {
    public CatalogServiceDTO(CatalogService service) {
        this(
                service.getId(),
                service.getName(),
                service.getDurationMinutes(),
                service.getPrice().toPlainString(),
                service.getActive(),
                service.getDepositRequired(),
                service.getDepositPercentage() != null ? service.getDepositPercentage().toPlainString() : null,
                service.getDepositRefundable(),
                computeDepositAmount(service),
                service.getCancellationWindowHours()
        );
    }

    private static String computeDepositAmount(CatalogService service) {
        if (Boolean.TRUE.equals(service.getDepositRequired()) && service.getDepositPercentage() != null) {
            return service.getPrice()
                    .multiply(service.getDepositPercentage())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                    .toPlainString();
        }
        return null;
    }
}

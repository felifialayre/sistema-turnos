package ar.uba.fi.ingsoft1.product_example.public_booking.dto;

import java.util.Optional;

public record PublicProviderSearchDTO(
        Optional<Long> serviceId,
        int page,
        int size,
        Optional<String> sort
) {
    public PublicProviderSearchDTO(Optional<Long> serviceId, int page, int size, Optional<String> sort) {
        this.serviceId = serviceId;
        this.page = Math.max(0, page);
        this.size = Math.max(1, Math.min(size, 100));
        this.sort = sort;
    }
}
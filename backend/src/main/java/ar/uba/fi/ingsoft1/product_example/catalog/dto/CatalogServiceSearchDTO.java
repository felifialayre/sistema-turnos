package ar.uba.fi.ingsoft1.product_example.catalog.dto;

import java.util.Optional;

public record CatalogServiceSearchDTO(
        Optional<Boolean> active,
        int page,
        int size,
        Optional<String> sort
) {
    public CatalogServiceSearchDTO(Optional<Boolean> active, int page, int size, Optional<String> sort) {
        this.active = active;
        this.page = Math.max(0, page);
        this.size = Math.max(1, Math.min(size, 100));
        this.sort = sort;
    }
}

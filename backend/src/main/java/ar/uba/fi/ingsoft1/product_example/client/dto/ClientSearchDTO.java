package ar.uba.fi.ingsoft1.product_example.client.dto;

import java.util.Optional;

public record ClientSearchDTO(
        int page,
        int size,
        Optional<String> sort
) {
    public ClientSearchDTO(int page, int size, Optional<String> sort) {
        this.page = Math.max(0, page);
        this.size = Math.max(1, Math.min(size, 100));
        this.sort = sort;
    }
}

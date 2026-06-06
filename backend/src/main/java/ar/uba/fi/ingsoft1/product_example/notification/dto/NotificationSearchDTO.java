package ar.uba.fi.ingsoft1.product_example.notification.dto;

import java.util.Optional;

public record NotificationSearchDTO(
        int page,
        int size,
        Optional<String> sort
) {
    public NotificationSearchDTO(int page, int size, Optional<String> sort) {
        this.page = Math.max(0, page);
        this.size = Math.max(1, Math.min(size, 100));
        this.sort = sort;
    }
}
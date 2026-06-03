package ar.uba.fi.ingsoft1.product_example.appointment;

import java.util.Optional;

record AppointmentSearchDTO(
        Optional<String> date,
        int page,
        int size,
        Optional<String> sort
) {
    public AppointmentSearchDTO(Optional<String> date, int page, int size, Optional<String> sort) {
        this.date = date;
        this.page = Math.max(0, page);
        this.size = Math.max(1, Math.min(size, 100));
        this.sort = sort;
    }
}

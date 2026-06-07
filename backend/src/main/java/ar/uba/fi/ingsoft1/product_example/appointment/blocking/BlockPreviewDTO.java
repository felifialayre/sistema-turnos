package ar.uba.fi.ingsoft1.product_example.appointment.blocking;

import java.util.List;

public record BlockPreviewDTO(
        int affectedAppointments,
        List<String> clientNames,
        boolean alreadyBlocked
) {}

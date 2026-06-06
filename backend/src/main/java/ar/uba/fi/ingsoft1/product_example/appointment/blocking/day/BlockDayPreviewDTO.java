package ar.uba.fi.ingsoft1.product_example.appointment.blocking.day;

import java.util.List;

public record BlockDayPreviewDTO(
    int affectedAppointments,
    List<String> clientNames,
    boolean alreadyBlocked
) {}
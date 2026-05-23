package ar.uba.fi.ingsoft1.product_example.user;

import jakarta.validation.constraints.Pattern;

public record ProviderProfileUpdateDTO(
    String nombreLocal,
    @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "Formato HH:mm")
    String horarioApertura,
    @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "Formato HH:mm")
    String horarioCierre
) {}
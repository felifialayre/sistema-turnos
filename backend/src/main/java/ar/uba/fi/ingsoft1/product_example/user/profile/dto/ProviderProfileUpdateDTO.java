package ar.uba.fi.ingsoft1.product_example.user.profile.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;

public record ProviderProfileUpdateDTO(
    String nombreLocal,
    @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "Formato HH:mm")
    String horarioApertura,
    @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "Formato HH:mm")
    String horarioCierre,
    List<Integer> diasAtencion,
    Map<Integer, DayScheduleInput> horariosPorDia,
    @Size(max = 20, message = "El alias no puede superar los 20 caracteres")
    String transferAlias
) {
    public record DayScheduleInput(String apertura, String cierre) {}
}
package ar.uba.fi.ingsoft1.product_example.user;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public record ProviderProfileDTO(
    String nombre,
    String username,
    String rubro,
    String nombreLocal,
    String horarioApertura,
    String horarioCierre,
    List<Integer> diasAtencion
) {
    public static ProviderProfileDTO from(User user) {
        List<Integer> dias = null;
        if (user.getDiasAtencion() != null && !user.getDiasAtencion().isBlank()) {
            dias = Arrays.stream(user.getDiasAtencion().split(","))
                    .map(String::trim)
                    .map(Integer::parseInt)
                    .collect(Collectors.toList());
        }
        return new ProviderProfileDTO(
            user.getNombre(),
            user.getUsername(),
            user.getRubro(),
            user.getNombreLocal(),
            user.getHorarioApertura(),
            user.getHorarioCierre(),
            dias
        );
    }
}
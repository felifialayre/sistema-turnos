package ar.uba.fi.ingsoft1.product_example.user.profile.dto;

import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public record ProviderProfileDTO(
    String nombre,
    String username,
    String rubro,
    String nombreLocal,
    String horarioApertura,
    String horarioCierre,
    List<Integer> diasAtencion,
    Map<Integer, DayScheduleDTO> horariosPorDia,
    String transferAlias,
    String telegramBotLink
) {
    public record DayScheduleDTO(String apertura, String cierre) {}

    public static ProviderProfileDTO from(User user) {
        List<Integer> dias = null;
        if (user.getDiasAtencion() != null && !user.getDiasAtencion().isBlank()) {
            dias = Arrays.stream(user.getDiasAtencion().split(","))
                    .map(String::trim)
                    .map(Integer::parseInt)
                    .collect(Collectors.toList());
        }

        Map<Integer, DayScheduleDTO> horariosPorDia = null;
        if (user.getHorariosPorDia() != null && !user.getHorariosPorDia().isBlank()) {
            try {
                ObjectMapper mapper = new ObjectMapper();
                Map<String, String> raw = mapper.readValue(
                    user.getHorariosPorDia(),
                    new TypeReference<Map<String, String>>() {}
                );
                horariosPorDia = raw.entrySet().stream()
                    .collect(Collectors.toMap(
                        e -> Integer.parseInt(e.getKey()),
                        e -> {
                            String[] parts = e.getValue().split("-");
                            return new DayScheduleDTO(parts[0], parts[1]);
                        }
                    ));
            } catch (Exception ignored) {}
        }

        return new ProviderProfileDTO(
            user.getNombre(),
            user.getUsername(),
            user.getRubro(),
            user.getNombreLocal(),
            user.getHorarioApertura(),
            user.getHorarioCierre(),
            dias,
            horariosPorDia,
            user.getTransferAlias(),
            user.getTelegramBotLink()
        );
    }
}
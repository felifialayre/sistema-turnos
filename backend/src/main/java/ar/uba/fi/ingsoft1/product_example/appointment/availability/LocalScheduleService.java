package ar.uba.fi.ingsoft1.product_example.appointment.availability;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.shared.exception.InvalidDomainException;

@Service
public class LocalScheduleService {

    public record TimeWindow(LocalTime open, LocalTime close) {}

    public Optional<TimeWindow> computeLocalWindow(User provider, LocalDate date) {
        if (nadaConfigurado(provider)) return Optional.empty();

        int dayOfWeek = date.getDayOfWeek().getValue();

        String diasAtencionStr = provider.getDiasAtencion();
        if (diasAtencionStr != null && !diasAtencionStr.isBlank() && !parseDiasAtencion(diasAtencionStr).contains(dayOfWeek)) {
            return Optional.empty();
        }

        Map<Integer, String> perDia = parseHorariosPorDia(provider.getHorariosPorDia());
        String entry = perDia.get(dayOfWeek);
        if (entry != null && entry.contains("-")) {
            String[] parts = entry.split("-");
            try {
                return Optional.of(new TimeWindow(
                        LocalTime.parse(parts[0].trim()),
                        LocalTime.parse(parts[1].trim())));
            } catch (Exception ignored) {}
        }

        String aperturaGeneral = provider.getHorarioApertura();
        String cierreGeneral = provider.getHorarioCierre();
        if (aperturaGeneral != null && !aperturaGeneral.isBlank()
                && cierreGeneral != null && !cierreGeneral.isBlank()) {
            try {
                return Optional.of(new TimeWindow(
                        LocalTime.parse(aperturaGeneral.trim()),
                        LocalTime.parse(cierreGeneral.trim())));
            } catch (Exception ignored) {}
        }

        return Optional.empty();
    }

    public void validateSlotWithinLocalHours(User provider, LocalDate date,
                                             LocalTime startTime, int durationMinutes) {
        if (nadaConfigurado(provider)) {
            throw new InvalidDomainException("El prestador todavía no configuró el horario del local.");
        }

        Optional<TimeWindow> windowOpt = computeLocalWindow(provider, date);
        if (windowOpt.isEmpty()) {
            throw new InvalidDomainException("El horario está fuera de la jornada del local.");
        }
        TimeWindow window = windowOpt.get();
        LocalTime endTime = startTime.plusMinutes(durationMinutes);
        if (startTime.isBefore(window.open()) || endTime.isAfter(window.close())) {
            throw new InvalidDomainException("El horario está fuera de la jornada del local.");
        }
    }

    public Set<Integer> getOpenDays(User provider) {
        String diasAtencionStr = provider.getDiasAtencion();
        if (diasAtencionStr == null || diasAtencionStr.isBlank()) {
            return Collections.emptySet();
        }
        Set<Integer> diasListados = parseDiasAtencion(diasAtencionStr);

        boolean generalOk = provider.getHorarioApertura() != null && !provider.getHorarioApertura().isBlank()
                         && provider.getHorarioCierre()  != null && !provider.getHorarioCierre().isBlank();

        Map<Integer, String> perDia = parseHorariosPorDia(provider.getHorariosPorDia());

        return diasListados.stream()
                .filter(d -> {
                    String entry = perDia.get(d);
                    boolean perDiaOk = entry != null && entry.contains("-");
                    return perDiaOk || generalOk;
                })
                .collect(Collectors.toSet());
    }

    public boolean hasAnyHoursConfigured(User provider) {
        return !getOpenDays(provider).isEmpty();
    }

    // ---------- private helpers  ----------

    private boolean nadaConfigurado(User provider) {
        return (provider.getDiasAtencion() == null || provider.getDiasAtencion().isBlank())
            && (provider.getHorariosPorDia() == null || provider.getHorariosPorDia().isBlank())
            && (provider.getHorarioApertura() == null || provider.getHorarioApertura().isBlank())
            && (provider.getHorarioCierre()  == null || provider.getHorarioCierre().isBlank());
    }

    private Set<Integer> parseDiasAtencion(String csv) {
        return Arrays.stream(csv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(Integer::parseInt)
                .collect(Collectors.toSet());
    }

    private Map<Integer, String> parseHorariosPorDia(String json) {
        if (json == null || json.isBlank()) return Collections.emptyMap();
        try {
            Map<String, String> raw = new ObjectMapper().readValue(
                    json, new TypeReference<Map<String, String>>() {});
            return raw.entrySet().stream()
                    .collect(Collectors.toMap(
                            e -> Integer.parseInt(e.getKey()),
                            Map.Entry::getValue));
        } catch (Exception ignored) {
            return Collections.emptyMap();
        }
    }
}

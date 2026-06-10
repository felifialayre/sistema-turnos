package ar.uba.fi.ingsoft1.product_example.public_booking.service;

import ar.uba.fi.ingsoft1.product_example.appointment.availability.LocalScheduleService;
import ar.uba.fi.ingsoft1.product_example.catalog.dto.CatalogServiceDTO;
import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.repository.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.public_booking.dto.PublicProviderDTO;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfigRepository;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PublicProviderService {

    private final ProviderLookupService providerLookupService;
    private final CatalogServiceRepository catalogServiceRepository;
    private final LocalScheduleService localScheduleService;
    private final ScheduleConfigRepository scheduleConfigRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Transactional(readOnly = true)
    public List<Integer> getActiveDays(String slug, Long serviceId) {
        User provider = providerLookupService.findBySlug(slug);
        CatalogService service = catalogServiceRepository.findById(serviceId)
                .filter(s -> s.getUser().getId().equals(provider.getId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found."));

        Set<Integer> localOpenDays = localScheduleService.getOpenDays(provider);

        return scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(service)
                .stream()
                .filter(c -> Boolean.TRUE.equals(c.getActive()))
                .filter(c -> localOpenDays.contains(c.getDayOfWeek()))
                .map(c -> c.getDayOfWeek() == 7 ? 0 : c.getDayOfWeek())
                .toList();
    }

    @Transactional(readOnly = true)
    public PublicProviderDTO getProviderDetails(String slug) {
        User provider = providerLookupService.findBySlug(slug);

        List<CatalogServiceDTO> services = catalogServiceRepository.findByUserAndActive(provider, true)
                .stream()
                .map(CatalogServiceDTO::new)
                .toList();

        List<Integer> dias = parseDiasAtencion(provider.getDiasAtencion());
        Map<Integer, PublicProviderDTO.DayScheduleDTO> horariosPorDia = parseHorariosPorDia(provider.getHorariosPorDia());
        boolean bookingReady = localScheduleService.hasAnyHoursConfigured(provider);
        String displayName = resolveDisplayName(provider);

        return new PublicProviderDTO(
                displayName,
                provider.getRubro() != null ? provider.getRubro() : "Sin definir",
                provider.getPublicBookingUrl(),
                services.size(),
                services,
                provider.getHorarioApertura(),
                provider.getHorarioCierre(),
                dias,
                horariosPorDia,
                provider.getTransferAlias(),
                bookingReady
        );
    }

    private List<Integer> parseDiasAtencion(String diasStr) {
        if (diasStr == null || diasStr.isBlank()) return null;
        return Arrays.stream(diasStr.split(","))
                .map(String::trim)
                .map(Integer::parseInt)
                .collect(Collectors.toList());
    }

    private Map<Integer, PublicProviderDTO.DayScheduleDTO> parseHorariosPorDia(String horariosStr) {
        if (horariosStr == null || horariosStr.isBlank()) return null;
        try {
            Map<String, String> raw = objectMapper.readValue(horariosStr, new TypeReference<Map<String, String>>() {});
            return raw.entrySet().stream()
                    .collect(Collectors.toMap(
                            e -> Integer.parseInt(e.getKey()),
                            e -> {
                                String[] parts = e.getValue().split("-");
                                return new PublicProviderDTO.DayScheduleDTO(parts[0], parts[1]);
                            }
                    ));
        } catch (Exception e) {
            return null;
        }
    }

    private String resolveDisplayName(User provider) {
        if (provider.getNombreLocal() != null && !provider.getNombreLocal().isBlank()) {
            return provider.getNombreLocal();
        }
        return (provider.getNombre() != null && !provider.getNombre().isBlank()) ? provider.getNombre() : provider.getUsername();
    }
}
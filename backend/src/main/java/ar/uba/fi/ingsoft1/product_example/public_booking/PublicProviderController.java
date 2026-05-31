package ar.uba.fi.ingsoft1.product_example.public_booking;

import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentCreateDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentService;
import ar.uba.fi.ingsoft1.product_example.appointment.SlotHoldCreateDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.SlotHoldDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.SlotHoldService;
import ar.uba.fi.ingsoft1.product_example.catalog.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.catalog.CatalogServiceDTO;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfigRepository;
import ar.uba.fi.ingsoft1.product_example.employee.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.shared.PageResponse;
import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.UserRole;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.transaction.annotation.Transactional;
import jakarta.validation.Valid;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/public/providers")
@RequiredArgsConstructor
@Tag(name = "Public provider")
class PublicProviderController {

    private final UserRepository userRepository;
    private final CatalogServiceRepository catalogServiceRepository;
    private final AppointmentService appointmentService;
    private final SlotHoldService slotHoldService;
    private final EmployeeRepository employeeRepository;
    private final ScheduleConfigRepository scheduleConfigRepository;

    @GetMapping("/{slug}/services/{serviceId}/active-days")
    List<Integer> getActiveDays(
            @PathVariable String slug,
            @PathVariable Long serviceId
    ) {
        User provider = findProviderBySlug(slug);
        ar.uba.fi.ingsoft1.product_example.catalog.CatalogService service =
                catalogServiceRepository.findById(serviceId)
                        .filter(s -> s.getUser().getId().equals(provider.getId()))
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found."));

        java.util.Set<Integer> localOpenDays = computeLocalOpenDays(provider);

        return scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(service)
                .stream()
                .filter(c -> Boolean.TRUE.equals(c.getActive()))
                .filter(c -> localOpenDays.contains(c.getDayOfWeek()))
                .map(c -> c.getDayOfWeek() == 7 ? 0 : c.getDayOfWeek())
                .toList();
    }

    private java.util.Set<Integer> computeLocalOpenDays(User provider) {
        String diasAtencionStr = provider.getDiasAtencion();
        if (diasAtencionStr == null || diasAtencionStr.isBlank()) {
            return java.util.Collections.emptySet();
        }
        java.util.Set<Integer> diasListados = Arrays.stream(diasAtencionStr.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(Integer::parseInt)
                .collect(java.util.stream.Collectors.toSet());

        boolean generalOk = provider.getHorarioApertura() != null && !provider.getHorarioApertura().isBlank()
                         && provider.getHorarioCierre()  != null && !provider.getHorarioCierre().isBlank();

        java.util.Set<Integer> diasConPerDia = java.util.Collections.emptySet();
        String horariosPorDiaStr = provider.getHorariosPorDia();
        if (horariosPorDiaStr != null && !horariosPorDiaStr.isBlank()) {
            try {
                Map<String, String> raw = new ObjectMapper().readValue(
                        horariosPorDiaStr, new TypeReference<Map<String, String>>() {});
                diasConPerDia = raw.entrySet().stream()
                        .filter(e -> e.getValue() != null && e.getValue().contains("-"))
                        .map(e -> Integer.parseInt(e.getKey()))
                        .collect(java.util.stream.Collectors.toSet());
            } catch (Exception ignored) {}
        }

        final java.util.Set<Integer> perDia = diasConPerDia;
        return diasListados.stream()
                .filter(d -> perDia.contains(d) || generalOk)
                .collect(java.util.stream.Collectors.toSet());
    }

    @GetMapping("/{slug}")
    PublicProviderDTO getProvider(@PathVariable String slug) {
        User provider = findProviderBySlug(slug);

        List<CatalogServiceDTO> services = catalogServiceRepository.findByUserAndActive(provider, true)
                .stream()
                .map(CatalogServiceDTO::new)
                .toList();

        List<Integer> dias = null;
        if (provider.getDiasAtencion() != null && !provider.getDiasAtencion().isBlank()) {
            dias = Arrays.stream(provider.getDiasAtencion().split(","))
                    .map(String::trim)
                    .map(Integer::parseInt)
                    .collect(Collectors.toList());
        }

        String displayName = (provider.getNombreLocal() != null && !provider.getNombreLocal().isBlank())
                ? provider.getNombreLocal()
                : (provider.getNombre() != null && !provider.getNombre().isBlank() ? provider.getNombre() : provider.getUsername());

        Map<Integer, PublicProviderDTO.DayScheduleDTO> horariosPorDia = null;
        if (provider.getHorariosPorDia() != null && !provider.getHorariosPorDia().isBlank()) {
            try {
                ObjectMapper mapper = new ObjectMapper();
                Map<String, String> raw = mapper.readValue(
                    provider.getHorariosPorDia(),
                    new TypeReference<Map<String, String>>() {}
                );
                horariosPorDia = raw.entrySet().stream()
                    .collect(Collectors.toMap(
                        e -> Integer.parseInt(e.getKey()),
                        e -> {
                            String[] parts = e.getValue().split("-");
                            return new PublicProviderDTO.DayScheduleDTO(parts[0], parts[1]);
                        }
                    ));
            } catch (Exception ignored) {}
        }

        boolean bookingReady = hasAnyLocalHoursConfigured(provider);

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

    private boolean hasAnyLocalHoursConfigured(User provider) {
        boolean diasOk = provider.getDiasAtencion() != null && !provider.getDiasAtencion().isBlank();
        if (!diasOk) return false;
        boolean perDiaOk = provider.getHorariosPorDia() != null && !provider.getHorariosPorDia().isBlank();
        boolean generalOk = provider.getHorarioApertura() != null && !provider.getHorarioApertura().isBlank()
                         && provider.getHorarioCierre()  != null && !provider.getHorarioCierre().isBlank();
        return perDiaOk || generalOk;
    }

    @GetMapping("/{slug}/employees")
    @Transactional(readOnly = true)
    PageResponse<PublicEmployeeDTO> getEmployeesForService(
            @PathVariable String slug,
            @RequestParam Long serviceId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sort
    ) {
        User provider = findProviderBySlug(slug);

        List<PublicEmployeeDTO> allItems = employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true)
                .stream()
                .filter(emp -> emp.getAssignedServices().stream().anyMatch(s -> s.getId().equals(serviceId)))
                .map(emp -> new PublicEmployeeDTO(emp.getId(), emp.getName(), emp.getRole()))
                .toList();

        long totalElements = allItems.size();
        int startIdx = page * size;
        int endIdx = Math.min(startIdx + size, allItems.size());

        List<PublicEmployeeDTO> pageContent = allItems.subList(startIdx, endIdx);
        return PageResponse.of(pageContent, page, size, totalElements);
    }

    @GetMapping("/{slug}/available-slots")
    List<String> getAvailableSlots(
            @PathVariable String slug,
            @RequestParam Long serviceId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) String holdToken
    ) {
        User provider = findProviderBySlug(slug);
        return appointmentService.getAvailableSlotsForProvider(provider, serviceId, date, employeeId, holdToken);
    }

    @PostMapping("/{slug}/appointments")
    @ResponseStatus(HttpStatus.CREATED)
    AppointmentDTO createAppointment(
            @PathVariable String slug,
            @Valid @RequestBody AppointmentCreateDTO data,
            @RequestParam(required = false) String holdToken
    ) {
        String token = holdToken != null ? holdToken : data.holdToken();
        AppointmentCreateDTO effectiveData = overrideEmailIfClientLoggedIn(data);
        return appointmentService.createPublicAppointment(findProviderBySlug(slug), effectiveData, token);
    }

    private AppointmentCreateDTO overrideEmailIfClientLoggedIn(AppointmentCreateDTO data) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof JwtUserDetails jwt)) {
            return data;
        }
        if (jwt.role() != UserRole.USER) {
            return data;
        }
        String email = jwt.username();
        if (email == null || email.isBlank()) {
            return data;
        }
        return new AppointmentCreateDTO(
                data.catalogServiceId(),
                data.employeeId(),
                data.date(),
                data.startTime(),
                data.clientName(),
                data.clientLastName(),
                email,
                data.clientPhone(),
                data.internalNote(),
                data.telegramChatId(),
                data.paymentStatus(),
                data.amountPaid(),
                data.paymentMethod(),
                data.holdToken()
        );
    }

    @PostMapping("/{slug}/slot-holds")
    @ResponseStatus(HttpStatus.CREATED)
    SlotHoldDTO createSlotHold(
            @PathVariable String slug,
            @Valid @RequestBody SlotHoldCreateDTO data
    ) {
        return slotHoldService.createHold(findProviderBySlug(slug), data);
    }

    @GetMapping("/{slug}/slot-holds/{token}")
    SlotHoldDTO getSlotHold(@PathVariable String slug, @PathVariable String token) {
        return slotHoldService.getActiveHold(token);
    }

    @DeleteMapping("/{slug}/slot-holds/{token}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void releaseSlotHold(@PathVariable String slug, @PathVariable String token) {
        slotHoldService.releaseHold(token);
    }

    private User findProviderBySlug (String slug) {
        return userRepository.findAll().stream()
                .filter(user -> user.getRole() == UserRole.ADMIN)
                .filter(user -> matchesSlug(user, slug))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Prestador no encontrado."));
    }

    private boolean matchesSlug(User user, String slug) {
        String username = user.getUsername();
        String expectedSlug = username.contains("@") ? username.substring(0, username.indexOf("@")) : username;
        return expectedSlug.equalsIgnoreCase(slug);
    }
}
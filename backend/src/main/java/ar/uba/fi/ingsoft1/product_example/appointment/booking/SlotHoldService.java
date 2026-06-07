package ar.uba.fi.ingsoft1.product_example.appointment.booking;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentService;
import ar.uba.fi.ingsoft1.product_example.appointment.availability.SlotAvailabilityService;

import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.repository.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
@RequiredArgsConstructor
public class SlotHoldService {

    private final SlotHoldRepository slotHoldRepository;
    private final CatalogServiceRepository catalogServiceRepository;
    private final EmployeeRepository employeeRepository;
    private final AppointmentService appointmentService;
    private final SlotAvailabilityService slotAvailabilityService;

    @Value("${app.booking.hold-minutes:5}")
    private int holdMinutes;

    public SlotHoldDTO createHold(User provider, SlotHoldCreateDTO dto) {
        CatalogService service = catalogServiceRepository.findById(dto.catalogServiceId())
                .filter(s -> s.getUser().getId().equals(provider.getId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found."));

        boolean stillAvailable = slotAvailabilityService
                .getAvailableSlotsForProvider(provider, dto.catalogServiceId(), dto.date(), dto.employeeId())
                .contains(dto.startTime().toString());
        if (!stillAvailable) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El horario seleccionado ya no está disponible.");
        }

        Employee employee = dto.employeeId() != null
                ? ownedEmployee(provider, dto.employeeId())
                : appointmentService.resolveEmployeeForHold(provider, service, dto.date(), dto.startTime());

        LocalTime endTime = dto.startTime().plusMinutes(service.getDurationMinutes());
        LocalDateTime now = LocalDateTime.now();
        SlotHold hold = new SlotHold(
                provider, employee, service, dto.date(), dto.startTime(), endTime,
                UUID.randomUUID().toString(), now.plusMinutes(holdMinutes), now);

        return SlotHoldDTO.from(slotHoldRepository.save(hold));
    }

    public SlotHoldDTO getActiveHold(String token) {
        SlotHold hold = slotHoldRepository.findByToken(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.GONE,
                        "La reserva temporal no existe o ya venció."));
        if (!hold.isActive(LocalDateTime.now())) {
            slotHoldRepository.delete(hold);
            throw new ResponseStatusException(HttpStatus.GONE, "Tu reserva temporal venció. Elegí otro horario.");
        }
        return SlotHoldDTO.from(hold);
    }

    public void releaseHold(String token) {
        slotHoldRepository.findByToken(token).ifPresent(slotHoldRepository::delete);
    }

    @Scheduled(fixedDelay = 60_000)
    public void purgeExpiredHolds() {
        slotHoldRepository.deleteByExpiresAtBefore(LocalDateTime.now());
    }

    private Employee ownedEmployee(User provider, Long employeeId) {
        return employeeRepository.findById(employeeId)
                .filter(e -> e.getUser().getId().equals(provider.getId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found."));
    }

    public List<SlotHold> findActiveHolds(User provider, LocalDate date, String excludeHoldToken) {
        return slotHoldRepository.findByProviderAndDateAndExpiresAtAfter(provider, date, LocalDateTime.now())
                .stream()
                .filter(h -> excludeHoldToken == null || !excludeHoldToken.equals(h.getToken()))
                .toList();
    }

    public List<SlotHold> filterHoldsByEmployee(List<SlotHold> holds, Long employeeId) {
        return holds.stream()
                .filter(h -> employeeId == null
                        ? h.getEmployee() == null
                        : h.getEmployee() != null && h.getEmployee().getId().equals(employeeId))
                .toList();
    }
}

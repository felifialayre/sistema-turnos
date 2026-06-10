package ar.uba.fi.ingsoft1.product_example.appointment.booking;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.Block;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.BlockRepository;
import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.employee.entity.EmployeeAvailabilityConfig;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeAvailabilityConfigRepository;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;

@Service
@Transactional
public class EmployeeAssignmentService {

    private final AppointmentRepository appointmentRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeAvailabilityConfigRepository availabilityRepository;
    private final BlockRepository blockRepository;
    private final SlotHoldService slotHoldService;

    public EmployeeAssignmentService(
            AppointmentRepository appointmentRepository,
            EmployeeRepository employeeRepository,
            EmployeeAvailabilityConfigRepository availabilityRepository,
            BlockRepository blockRepository,
            @Lazy SlotHoldService slotHoldService) {
        this.appointmentRepository = appointmentRepository;
        this.employeeRepository = employeeRepository;
        this.availabilityRepository = availabilityRepository;
        this.blockRepository = blockRepository;
        this.slotHoldService = slotHoldService;
    }

    public Employee resolveEmployeeForHold(User provider, CatalogService service, LocalDate date, LocalTime startTime) {
        if (!hasActiveEmployees(provider)) {
            return null;
        }
        LocalTime endTime = startTime.plusMinutes(service.getDurationMinutes());
        Employee employee = autoAssignEmployee(provider, service, date, startTime, endTime);
        if (employee == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El horario seleccionado ya no está disponible.");
        }
        return employee;
    }

    public Employee autoAssignEmployee(User provider, CatalogService service, LocalDate date, LocalTime startTime,
            LocalTime endTime) {
        int dayOfWeek = date.getDayOfWeek().getValue();

        List<Appointment> allThatDay = appointmentRepository.findByProviderAndDate(provider, date);

        LocalDate weekStart = date.with(DayOfWeek.MONDAY);
        LocalDate weekEnd = date.with(DayOfWeek.SUNDAY);
        List<Appointment> allThatWeek = appointmentRepository.findByProviderAndDateBetween(provider, weekStart, weekEnd);

        List<SlotHold> activeHolds = slotHoldService.findActiveHolds(provider, date, null);

        List<Employee> candidates = employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true)
                .stream()
                .filter(e -> e.getAssignedServices().stream().anyMatch(s -> s.getId().equals(service.getId())))
                .filter(e -> !blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployee(provider, date, e))
                .sorted(Comparator
                        .comparingLong((Employee e) ->
                                allThatWeek.stream()
                                        .filter(a -> a.getEmployee() != null && a.getEmployee().getId().equals(e.getId()))
                                        .filter(a -> !Boolean.TRUE.equals(a.getCancelled()))
                                        .count()
                        )
                        .thenComparingLong(e ->
                                allThatDay.stream()
                                        .filter(a -> a.getEmployee() != null && a.getEmployee().getId().equals(e.getId()))
                                        .filter(a -> !Boolean.TRUE.equals(a.getCancelled()))
                                        .count()
                        )
                )
                .toList();

        for (Employee candidate : candidates) {
            Optional<EmployeeAvailabilityConfig> configOpt = availabilityRepository
                    .findByEmployeeOrderByDayOfWeekAsc(candidate)
                    .stream()
                    .filter(c -> c.getDayOfWeek().equals(dayOfWeek) && Boolean.TRUE.equals(c.getActive()))
                    .findFirst();

            if (configOpt.isEmpty())
                continue;

            EmployeeAvailabilityConfig config = configOpt.get();
            if (startTime.isBefore(config.getStartTime()) || endTime.isAfter(config.getEndTime()))
                continue;

            boolean blockedByRange = Block.applicablePartial(blockRepository.findByProviderAndDate(provider, date), candidate).stream()
                    .anyMatch(b -> b.getStartTime().isBefore(endTime) && b.getEndTime().isAfter(startTime));
            if (blockedByRange)
                continue;

            boolean heldByOtherClient = slotHoldService.filterHoldsByEmployee(activeHolds, candidate.getId()).stream()
                    .anyMatch(h -> h.overlaps(startTime, endTime));
            if (heldByOtherClient)
                continue;

            boolean overlaps = appointmentRepository.existsOverlappingEmployeeSlot(provider, candidate, date, startTime,
                    endTime);
            if (!overlaps)
                return candidate;
        }
        return null;
    }

    public boolean hasActiveEmployees(User provider) {
        return !employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true).isEmpty();
    }
}

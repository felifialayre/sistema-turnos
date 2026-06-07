package ar.uba.fi.ingsoft1.product_example.appointment.availability;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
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
import ar.uba.fi.ingsoft1.product_example.appointment.booking.SlotHold;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.SlotHoldService;
import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.repository.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.employee.entity.EmployeeAvailabilityConfig;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeAvailabilityConfigRepository;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfig;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfigRepository;
import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;

@Service
@Transactional
public class SlotAvailabilityService {

    private final AppointmentRepository appointmentRepository;
    private final BlockRepository blockRepository;
    private final CatalogServiceRepository catalogServiceRepository;
    private final ScheduleConfigRepository scheduleConfigRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeAvailabilityConfigRepository availabilityRepository;
    private final SlotHoldService slotHoldService;
    private final LocalScheduleService localScheduleService;
    private final CurrentUserResolver currentUserResolver;

    public SlotAvailabilityService(
            AppointmentRepository appointmentRepository,
            BlockRepository blockRepository,
            CatalogServiceRepository catalogServiceRepository,
            ScheduleConfigRepository scheduleConfigRepository,
            EmployeeRepository employeeRepository,
            EmployeeAvailabilityConfigRepository availabilityRepository,
            @Lazy SlotHoldService slotHoldService,
            LocalScheduleService localScheduleService,
            CurrentUserResolver currentUserResolver) {
        this.appointmentRepository = appointmentRepository;
        this.blockRepository = blockRepository;
        this.catalogServiceRepository = catalogServiceRepository;
        this.scheduleConfigRepository = scheduleConfigRepository;
        this.employeeRepository = employeeRepository;
        this.availabilityRepository = availabilityRepository;
        this.slotHoldService = slotHoldService;
        this.localScheduleService = localScheduleService;
        this.currentUserResolver = currentUserResolver;
    }

    public List<Block> findApplicablePartialBlocks(User provider, LocalDate date, Employee employee) {
        return blockRepository.findByProviderAndDate(provider, date)
                .stream()
                .filter(b -> !b.isFullDay())
                .filter(b -> b.getEmployee() == null
                        || (employee != null && b.getEmployee().getId().equals(employee.getId())))
                .toList();
    }

    public List<String> getAvailableSlotsForProvider(User provider, Long catalogServiceId, LocalDate date, Long employeeId) {
        return getAvailableSlotsForProvider(provider, catalogServiceId, date, employeeId, null);
    }

    public List<String> getAvailableSlotsForProvider(User provider, Long catalogServiceId, LocalDate date,
            Long employeeId, String excludeHoldToken) {
        CatalogService service = catalogServiceRepository.findById(catalogServiceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found."));

        if (!service.getUser().getId().equals(provider.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found.");
        }

        return getAvailableSlotsInternal(provider, service, date, employeeId, excludeHoldToken);
    }

    public List<String> getAvailableSlots(Long catalogServiceId, LocalDate date, Long employeeId) {
        User provider = currentUserResolver.get();

        CatalogService service = catalogServiceRepository.findById(catalogServiceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found."));

        if (!service.getUser().getId().equals(provider.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only query your own services.");
        }

        return getAvailableSlotsInternal(provider, service, date, employeeId, null);
    }

    private List<String> getAvailableSlotsInternal(User provider, CatalogService service, LocalDate date,
            Long employeeId, String excludeHoldToken) {
        List<SlotHold> activeHolds = slotHoldService.findActiveHolds(provider, date, excludeHoldToken);

        int dayOfWeek = date.getDayOfWeek().getValue();

        List<ScheduleConfig> configs = scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(service);
        ScheduleConfig scheduleConfig = configs.stream()
                .filter(c -> c.getDayOfWeek().equals(dayOfWeek) && Boolean.TRUE.equals(c.getActive()))
                .findFirst()
                .orElse(null);

        if (scheduleConfig == null)
            return List.of();

        int duration = service.getDurationMinutes();

        // Filtro de jornada del local: si está cerrado o sin configurar, no hay slots.
        Optional<LocalScheduleService.TimeWindow> localWindowOpt = localScheduleService.computeLocalWindow(provider, date);
        if (localWindowOpt.isEmpty())
            return List.of();
        int localOpenMin = toMinutes(localWindowOpt.get().open());
        int localCloseMin = toMinutes(localWindowOpt.get().close());

        if (employeeId != null) {
            Employee employee = employeeRepository.findById(employeeId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found."));

            if (!employee.getUser().getId().equals(provider.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Employee does not belong to your account.");
            }
            if (!Boolean.TRUE.equals(employee.getActive()) || Boolean.TRUE.equals(employee.getDeleted())) {
                return List.of();
            }
            if (employee.getAssignedServices().stream()
                    .noneMatch(assigned -> assigned.getId().equals(service.getId()))) {
                return List.of();
            }

            EmployeeAvailabilityConfig empConfig = availabilityRepository
                    .findByEmployeeOrderByDayOfWeekAsc(employee)
                    .stream()
                    .filter(c -> c.getDayOfWeek().equals(dayOfWeek) && Boolean.TRUE.equals(c.getActive()))
                    .findFirst()
                    .orElse(null);

            if (empConfig == null)
                return List.of();

            if (blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(provider, date)
                    || blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployee(provider, date, employee)) {
                return List.of();
            }

            int startMin = Math.max(
                    Math.max(toMinutes(scheduleConfig.getStartTime()), toMinutes(empConfig.getStartTime())),
                    localOpenMin);
            int endMin = Math.min(
                    Math.min(toMinutes(scheduleConfig.getEndTime()), toMinutes(empConfig.getEndTime())),
                    localCloseMin);
            if (startMin >= endMin)
                return List.of();

            int pauseMinutes = scheduleConfig.getPauseMinutes();
            List<String> slots = generateSlots(startMin, endMin, duration, pauseMinutes);
            slots = filterEmployeeBreak(slots, empConfig, duration);
            List<Appointment> existing = appointmentRepository.findByProviderAndDate(provider, date)
                    .stream()
                    .filter(a -> a.getEmployee() != null && a.getEmployee().getId().equals(employeeId))
                    .toList();

            List<Block> blockedRanges = findApplicablePartialBlocks(provider, date, employee);
            List<SlotHold> employeeHolds = slotHoldService.filterHoldsByEmployee(activeHolds, employeeId);

            return filterPastSlots(slots.stream().filter(slot -> {
                int slotStart = toMinutes(LocalTime.parse(slot));
                int slotEnd = slotStart + duration;
                boolean clashesAppointment = existing.stream().anyMatch(a -> {
                    int aStart = toMinutes(a.getStartTime());
                    int aEnd = toMinutes(a.getEndTime());
                    return aStart < slotEnd && aEnd > slotStart;
                });
                if (clashesAppointment)
                    return false;
                boolean clashesRange = blockedRanges.stream().anyMatch(b -> {
                    int bStart = toMinutes(b.getStartTime());
                    int bEnd = toMinutes(b.getEndTime());
                    return bStart < slotEnd && bEnd > slotStart;
                });
                if (clashesRange)
                    return false;
                return !overlapsAnyHold(employeeHolds, LocalTime.parse(slot), duration);
            }).toList(), date);

        } else {
            if (blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(provider, date)) {
                return List.of();
            }

            List<Employee> activeEmployees = employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true);
            List<Employee> candidates = activeEmployees.stream()
                    .filter(e -> e.getAssignedServices().stream().anyMatch(s -> s.getId().equals(service.getId())))
                    .filter(e -> !blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployee(provider, date, e))
                    .toList();

            List<Block> allRanges = blockRepository.findByProviderAndDate(provider, date).stream()
                    .filter(b -> !b.isFullDay())
                    .toList();

            if (candidates.isEmpty()) {
                if (!activeEmployees.isEmpty())
                    return List.of();

                List<Block> globalRanges = allRanges.stream()
                        .filter(b -> b.getEmployee() == null)
                        .toList();
                List<SlotHold> globalHolds = slotHoldService.filterHoldsByEmployee(activeHolds, null);

                int startMin = Math.max(toMinutes(scheduleConfig.getStartTime()), localOpenMin);
                int endMin = Math.min(toMinutes(scheduleConfig.getEndTime()), localCloseMin);
                if (startMin >= endMin)
                    return List.of();
                List<String> slots = generateSlots(startMin, endMin, duration, scheduleConfig.getPauseMinutes());
                List<Appointment> existing = appointmentRepository.findByProviderAndDate(provider, date)
                        .stream().filter(a -> a.getEmployee() == null).toList();
                return filterPastSlots(slots.stream().filter(slot -> {
                    int slotStart = toMinutes(LocalTime.parse(slot));
                    int slotEnd = slotStart + duration;
                    boolean clashesAppt = existing.stream().anyMatch(a -> {
                        int aStart = toMinutes(a.getStartTime());
                        int aEnd = toMinutes(a.getEndTime());
                        return aStart < slotEnd && aEnd > slotStart;
                    });
                    if (clashesAppt)
                        return false;
                    boolean clashesRange = globalRanges.stream().anyMatch(b -> {
                        int bStart = toMinutes(b.getStartTime());
                        int bEnd = toMinutes(b.getEndTime());
                        return bStart < slotEnd && bEnd > slotStart;
                    });
                    if (clashesRange)
                        return false;
                    return !overlapsAnyHold(globalHolds, LocalTime.parse(slot), duration);
                }).toList(), date);
            }

            List<Appointment> allExisting = appointmentRepository.findByProviderAndDate(provider, date);

            int schedStart = Math.max(toMinutes(scheduleConfig.getStartTime()), localOpenMin);
            int schedEnd = Math.min(toMinutes(scheduleConfig.getEndTime()), localCloseMin);
            if (schedStart >= schedEnd)
                return List.of();
            List<String> allSlots = generateSlots(schedStart, schedEnd, duration, scheduleConfig.getPauseMinutes());

            return filterPastSlots(allSlots.stream().filter(slot -> {
                int slotStart = toMinutes(LocalTime.parse(slot));
                int slotEnd = slotStart + duration;
                boolean globallyBlocked = allRanges.stream()
                        .filter(b -> b.getEmployee() == null)
                        .anyMatch(b -> toMinutes(b.getStartTime()) < slotEnd && toMinutes(b.getEndTime()) > slotStart);
                if (globallyBlocked)
                    return false;
                return candidates.stream().anyMatch(candidate -> {
                    EmployeeAvailabilityConfig empConfig = availabilityRepository
                            .findByEmployeeOrderByDayOfWeekAsc(candidate)
                            .stream()
                            .filter(c -> c.getDayOfWeek().equals(dayOfWeek) && Boolean.TRUE.equals(c.getActive()))
                            .findFirst().orElse(null);
                    if (empConfig == null)
                        return false;
                    if (slotStart < toMinutes(empConfig.getStartTime()) || slotEnd > toMinutes(empConfig.getEndTime()))
                        return false;
                    if (overlapsEmployeeBreak(empConfig, LocalTime.parse(slot), duration))
                        return false;
                    boolean clashesAppt = allExisting.stream()
                            .filter(a -> a.getEmployee() != null && a.getEmployee().getId().equals(candidate.getId()))
                            .anyMatch(a -> toMinutes(a.getStartTime()) < slotEnd
                                    && toMinutes(a.getEndTime()) > slotStart);
                    if (clashesAppt)
                        return false;
                    boolean blockedForCandidate = allRanges.stream()
                            .filter(b -> b.getEmployee() != null && b.getEmployee().getId().equals(candidate.getId()))
                            .anyMatch(b -> toMinutes(b.getStartTime()) < slotEnd
                                    && toMinutes(b.getEndTime()) > slotStart);
                    if (blockedForCandidate)
                        return false;
                    return !overlapsAnyHold(slotHoldService.filterHoldsByEmployee(activeHolds, candidate.getId()),
                            LocalTime.parse(slot), duration);
                });
            }).toList(), date);
        }
    }

    private boolean overlapsAnyHold(List<SlotHold> holds, LocalTime slotStart, int durationMinutes) {
        LocalTime slotEnd = slotStart.plusMinutes(durationMinutes);
        return holds.stream().anyMatch(h -> h.overlaps(slotStart, slotEnd));
    }

    private List<String> filterPastSlots(List<String> slots, LocalDate date) {
        ZoneId zone = ZoneId.of("America/Argentina/Buenos_Aires");
        LocalDate today = ZonedDateTime.now(zone).toLocalDate();
        if (!date.equals(today))
            return slots;
        LocalTime now = ZonedDateTime.now(zone).toLocalTime();
        return slots.stream()
                .filter(slot -> LocalTime.parse(slot).isAfter(now))
                .toList();
    }

    private int toMinutes(LocalTime t) {
        return t.getHour() * 60 + t.getMinute();
    }

    private List<String> generateSlots(int startMin, int endMin, int duration, int pause) {
        List<String> slots = new ArrayList<>();
        int current = startMin;
        while (current + duration <= endMin) {
            int h = current / 60;
            int m = current % 60;
            slots.add(String.format("%02d:%02d", h, m));
            current += duration + pause;
        }
        return slots;
    }

    private List<String> filterEmployeeBreak(List<String> slots, EmployeeAvailabilityConfig empConfig, int durationMinutes) {
        return slots.stream()
                .filter(slot -> !overlapsEmployeeBreak(empConfig, LocalTime.parse(slot), durationMinutes))
                .toList();
    }

    public boolean overlapsEmployeeBreak(EmployeeAvailabilityConfig empConfig, LocalTime startTime, int durationMinutes) {
        if (!Boolean.TRUE.equals(empConfig.getHasBreak())
                || empConfig.getBreakStartTime() == null
                || empConfig.getBreakEndTime() == null) {
            return false;
        }
        LocalTime endTime = startTime.plusMinutes(durationMinutes);
        return startTime.isBefore(empConfig.getBreakEndTime()) && endTime.isAfter(empConfig.getBreakStartTime());
    }
}

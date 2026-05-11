package ar.uba.fi.ingsoft1.product_example.appointment;

import ar.uba.fi.ingsoft1.product_example.catalog.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.employee.Employee;
import ar.uba.fi.ingsoft1.product_example.employee.EmployeeAvailabilityConfig;
import ar.uba.fi.ingsoft1.product_example.employee.EmployeeAvailabilityConfigRepository;
import ar.uba.fi.ingsoft1.product_example.employee.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfig;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfigRepository;
import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Isolation;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
@RequiredArgsConstructor
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final CatalogServiceRepository catalogServiceRepository;
    private final ScheduleConfigRepository scheduleConfigRepository;
    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeAvailabilityConfigRepository availabilityRepository;

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public AppointmentDTO createAppointment(AppointmentCreateDTO dto) {
        User provider = getCurrentUser();

        ZoneId zone = ZoneId.of("America/Argentina/Buenos_Aires");
        LocalDate today = ZonedDateTime.now(zone).toLocalDate();
        LocalTime now = ZonedDateTime.now(zone).toLocalTime();

        if (dto.date().isBefore(today) || (dto.date().isEqual(today) && dto.startTime().isBefore(now))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot create an appointment in the past.");
        }

        CatalogService service = catalogServiceRepository.findById(dto.catalogServiceId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found."));

        if (!service.getUser().getId().equals(provider.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only create appointments for your own services.");
        }
        if (!service.getActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Service is not available.");
        }

        if (dto.clientEmail() == null && dto.clientPhone() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Client must have at least an email or phone number.");
        }

        Employee employee = null;
        if (dto.employeeId() != null) {
            employee = employeeRepository.findById(dto.employeeId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found."));
            if (!employee.getUser().getId().equals(provider.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Employee does not belong to your account.");
            }
            if (!employee.getActive() || employee.getDeleted()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Employee is not available.");
            }
            if (employee.getAssignedServices().stream().noneMatch(assigned -> assigned.getId().equals(service.getId()))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Employee is not assigned to this service.");
            }
            validateSlotWithinEmployeeAvailability(employee, dto.date(), dto.startTime(), service.getDurationMinutes());
        } else {
            LocalTime endTime = dto.startTime().plusMinutes(service.getDurationMinutes());
            employee = autoAssignEmployee(provider, service, dto.date(), dto.startTime(), endTime);
            if (employee == null && hasActiveEmployees(provider)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No employee is available for this slot.");
            }
        }

        if (employee == null) {
            validateSlotWithinSchedule(service, dto.date(), dto.startTime(), service.getDurationMinutes());
        }

        LocalTime endTime = dto.startTime().plusMinutes(service.getDurationMinutes());

        boolean overlaps = employee != null
                ? appointmentRepository.existsOverlappingEmployeeSlot(provider, employee, dto.date(), dto.startTime(), endTime)
                : appointmentRepository.existsOverlappingProviderSlot(provider, dto.date(), dto.startTime(), endTime);

        if (overlaps) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The selected slot is already taken.");
        }

        Appointment appointment = new Appointment(
                service, provider, employee, dto.date(),
                dto.startTime(), endTime,
                dto.clientName(), dto.clientEmail(), dto.clientPhone(),
                dto.internalNote(), true
        );

        return AppointmentDTO.from(appointmentRepository.save(appointment));
    }

    public List<AppointmentDTO> getAppointmentsByDate(LocalDate date) {
        User provider = getCurrentUser();
        return appointmentRepository.findByProviderAndDate(provider, date)
                .stream()
                .map(AppointmentDTO::from)
                .toList();
    }

    public List<AppointmentDTO> getAppointmentsByRange(LocalDate from, LocalDate to) {
        User provider = getCurrentUser();
        return appointmentRepository.findByProviderAndDateBetween(provider, from, to)
                .stream()
                .map(AppointmentDTO::from)
                .toList();
    }

    public List<String> getAvailableSlots(Long catalogServiceId, LocalDate date, Long employeeId) {
        User provider = getCurrentUser();

        CatalogService service = catalogServiceRepository.findById(catalogServiceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found."));

        if (!service.getUser().getId().equals(provider.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only query your own services.");
        }

        int dayOfWeek = date.getDayOfWeek().getValue();

        List<ScheduleConfig> configs = scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(service);
        ScheduleConfig scheduleConfig = configs.stream()
                .filter(c -> c.getDayOfWeek().equals(dayOfWeek) && Boolean.TRUE.equals(c.getActive()))
                .findFirst()
                .orElse(null);

        if (scheduleConfig == null) return List.of();

        int duration = service.getDurationMinutes();

        if (employeeId != null) {
            Employee employee = employeeRepository.findById(employeeId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found."));

            if (!employee.getUser().getId().equals(provider.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Employee does not belong to your account.");
            }
            if (!Boolean.TRUE.equals(employee.getActive()) || Boolean.TRUE.equals(employee.getDeleted())) {
                return List.of();
            }
            if (employee.getAssignedServices().stream().noneMatch(assigned -> assigned.getId().equals(service.getId()))) {
                return List.of();
            }

            EmployeeAvailabilityConfig empConfig = availabilityRepository
                    .findByEmployeeOrderByDayOfWeekAsc(employee)
                    .stream()
                    .filter(c -> c.getDayOfWeek().equals(dayOfWeek) && Boolean.TRUE.equals(c.getActive()))
                    .findFirst()
                    .orElse(null);

            if (empConfig == null) return List.of();

            int startMin = toMinutes(empConfig.getStartTime());
            int endMin = toMinutes(empConfig.getEndTime());
            if (startMin >= endMin) return List.of();

            List<String> slots = generateSlots(startMin, endMin, duration, empConfig.getPauseMinutes());
            List<Appointment> existing = appointmentRepository.findByProviderAndDate(provider, date)
                    .stream()
                    .filter(a -> a.getEmployee() != null && a.getEmployee().getId().equals(employeeId))
                    .toList();

            return filterPastSlots(slots.stream().filter(slot -> {
                int slotStart = toMinutes(LocalTime.parse(slot));
                int slotEnd = slotStart + duration;
                return existing.stream().noneMatch(a -> {
                    int aStart = toMinutes(a.getStartTime());
                    int aEnd = toMinutes(a.getEndTime());
                    return aStart < slotEnd && aEnd > slotStart;
                });
            }).toList(), date);

        } else {
            List<Employee> activeEmployees = employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true);
            List<Employee> candidates = activeEmployees
                    .stream()
                    .filter(e -> e.getAssignedServices().stream().anyMatch(s -> s.getId().equals(service.getId())))
                    .toList();

            if (candidates.isEmpty()) {
                if (!activeEmployees.isEmpty()) return List.of();

                int startMin = toMinutes(scheduleConfig.getStartTime());
                int endMin = toMinutes(scheduleConfig.getEndTime());
                List<String> slots = generateSlots(startMin, endMin, duration, scheduleConfig.getPauseMinutes());
                List<Appointment> existing = appointmentRepository.findByProviderAndDate(provider, date)
                        .stream().filter(a -> a.getEmployee() == null).toList();
                return filterPastSlots(slots.stream().filter(slot -> {
                    int slotStart = toMinutes(LocalTime.parse(slot));
                    int slotEnd = slotStart + duration;
                    return existing.stream().noneMatch(a -> {
                        int aStart = toMinutes(a.getStartTime());
                        int aEnd = toMinutes(a.getEndTime());
                        return aStart < slotEnd && aEnd > slotStart;
                    });
                }).toList(), date);
            }

            List<Appointment> allExisting = appointmentRepository.findByProviderAndDate(provider, date);
            
            int schedStart = toMinutes(scheduleConfig.getStartTime());
            int schedEnd = toMinutes(scheduleConfig.getEndTime());

            for (Employee candidate : candidates) {
                EmployeeAvailabilityConfig empConfig = availabilityRepository
                        .findByEmployeeOrderByDayOfWeekAsc(candidate)
                        .stream()
                        .filter(c -> c.getDayOfWeek().equals(dayOfWeek) && Boolean.TRUE.equals(c.getActive()))
                        .findFirst().orElse(null);
                
                if (empConfig != null) {
                    schedStart = Math.min(schedStart, toMinutes(empConfig.getStartTime()));
                    schedEnd = Math.max(schedEnd, toMinutes(empConfig.getEndTime()));
                }
            }

            List<String> allSlots = generateSlots(schedStart, schedEnd, duration, scheduleConfig.getPauseMinutes());

            return filterPastSlots(allSlots.stream().filter(slot -> {
                int slotStart = toMinutes(LocalTime.parse(slot));
                int slotEnd = slotStart + duration;
                return candidates.stream().anyMatch(candidate -> {
                    EmployeeAvailabilityConfig empConfig = availabilityRepository
                            .findByEmployeeOrderByDayOfWeekAsc(candidate)
                            .stream()
                            .filter(c -> c.getDayOfWeek().equals(dayOfWeek) && Boolean.TRUE.equals(c.getActive()))
                            .findFirst().orElse(null);
                    if (empConfig == null) return false;
                    if (slotStart < toMinutes(empConfig.getStartTime()) || slotEnd > toMinutes(empConfig.getEndTime())) return false;
                    return allExisting.stream()
                            .filter(a -> a.getEmployee() != null && a.getEmployee().getId().equals(candidate.getId()))
                            .noneMatch(a -> {
                                int aStart = toMinutes(a.getStartTime());
                                int aEnd = toMinutes(a.getEndTime());
                                return aStart < slotEnd && aEnd > slotStart;
                            });
                });
            }).toList(), date);
        }
    }

    private List<String> filterPastSlots(List<String> slots, LocalDate date) {
        ZoneId zone = ZoneId.of("America/Argentina/Buenos_Aires");
        LocalDate today = ZonedDateTime.now(zone).toLocalDate();
        if (!date.equals(today)) return slots;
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

    public void cancelAppointment(Long appointmentId) {
        User provider = getCurrentUser();

        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found."));

        if (!appointment.getProvider().getId().equals(provider.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only cancel your own appointments.");
        }

        if (Boolean.TRUE.equals(appointment.getCancelled())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Appointment is already cancelled.");
        }

        LocalDate today = LocalDate.now();
        LocalTime now = LocalTime.now();
        boolean isPast = appointment.getDate().isBefore(today)
                || (appointment.getDate().isEqual(today) && appointment.getStartTime().isBefore(now));

        if (isPast) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot cancel a past appointment.");
        }

        appointment.setCancelled(true);
        appointment.setCancellationReason("cancelación del prestador");
        appointment.setCancelledAt(LocalDateTime.now());
        appointmentRepository.save(appointment);
    }

    public BlockDayPreviewDTO previewBlockDay(LocalDate date) {
        User provider = getCurrentUser();

        LocalDate today = LocalDate.now();
        LocalTime now = LocalTime.now();

        List<Appointment> affected = appointmentRepository.findAllIncludingCancelledByProviderAndDate(provider, date)
                .stream()
                .filter(a -> !Boolean.TRUE.equals(a.getCancelled()))
                .filter(a -> a.getDate().isAfter(today)
                        || (a.getDate().isEqual(today) && a.getStartTime().isAfter(now)))
                .toList();

        return new BlockDayPreviewDTO(
                affected.size(),
                affected.stream().map(Appointment::getClientName).toList()
        );
    }

    public void blockDay(BlockDayDTO dto) {
        User provider = getCurrentUser();

        if (!dto.date().isAfter(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Can only block future days.");
        }

        List<Appointment> toCancel = appointmentRepository.findAllIncludingCancelledByProviderAndDate(provider, dto.date())
                .stream()
                .filter(a -> !Boolean.TRUE.equals(a.getCancelled()))
                .toList();

        String reason = dto.reason() != null && !dto.reason().isBlank()
                ? dto.reason()
                : "cancelación del prestador";

        for (Appointment a : toCancel) {
            a.setCancelled(true);
            a.setCancellationReason(reason);
            a.setCancelledAt(LocalDateTime.now());
        }

        appointmentRepository.saveAll(toCancel);
    }

    private Employee autoAssignEmployee(User provider, CatalogService service, LocalDate date, LocalTime startTime, LocalTime endTime) {
        int dayOfWeek = date.getDayOfWeek().getValue();

        List<Employee> candidates = employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true)
                .stream()
                .filter(e -> e.getAssignedServices().stream().anyMatch(s -> s.getId().equals(service.getId())))
                .toList();

        for (Employee candidate : candidates) {
            Optional<EmployeeAvailabilityConfig> configOpt = availabilityRepository
                    .findByEmployeeOrderByDayOfWeekAsc(candidate)
                    .stream()
                    .filter(c -> c.getDayOfWeek().equals(dayOfWeek) && Boolean.TRUE.equals(c.getActive()))
                    .findFirst();

            if (configOpt.isEmpty()) continue;

            EmployeeAvailabilityConfig config = configOpt.get();
            if (startTime.isBefore(config.getStartTime()) || endTime.isAfter(config.getEndTime())) continue;

            boolean overlaps = appointmentRepository.existsOverlappingEmployeeSlot(provider, candidate, date, startTime, endTime);
            if (!overlaps) return candidate;
        }

        return null;
    }

    private boolean hasActiveEmployees(User provider) {
        return !employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true).isEmpty();
    }

    private void validateSlotWithinSchedule(CatalogService service, LocalDate date, LocalTime startTime, int durationMinutes) {
        int dayOfWeek = date.getDayOfWeek().getValue();

        List<ScheduleConfig> configs = scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(service);
        ScheduleConfig config = configs.stream()
                .filter(c -> c.getDayOfWeek().equals(dayOfWeek))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "No schedule configured for this day."));

        if (!config.getActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The provider does not work on this day.");
        }

        LocalTime endTime = startTime.plusMinutes(durationMinutes);

        if (startTime.isBefore(config.getStartTime()) || endTime.isAfter(config.getEndTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The slot is outside the working hours.");
        }
    }

    private void validateSlotWithinEmployeeAvailability(
            Employee employee,
            LocalDate date,
            LocalTime startTime,
            int durationMinutes
    ) {
        int dayOfWeek = date.getDayOfWeek().getValue();

        EmployeeAvailabilityConfig config = availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(employee)
                .stream()
                .filter(c -> c.getDayOfWeek().equals(dayOfWeek))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "No employee availability configured for this day."));

        if (!Boolean.TRUE.equals(config.getActive())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Employee is not available on this day.");
        }

        LocalTime endTime = startTime.plusMinutes(durationMinutes);

        if (startTime.isBefore(config.getStartTime()) || endTime.isAfter(config.getEndTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The slot is outside the employee availability.");
        }
    }

    private User getCurrentUser() {
        JwtUserDetails userDetails = (JwtUserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return userRepository.findByUsername(userDetails.username())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
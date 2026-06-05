package ar.uba.fi.ingsoft1.product_example.appointment;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.catalog.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.employee.Employee;
import ar.uba.fi.ingsoft1.product_example.employee.EmployeeAvailabilityConfig;
import ar.uba.fi.ingsoft1.product_example.employee.EmployeeAvailabilityConfigRepository;
import ar.uba.fi.ingsoft1.product_example.employee.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.notification.NotificationService;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfig;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfigRepository;
import ar.uba.fi.ingsoft1.product_example.telegram.TelegramBotService;
import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRepository;

@Service
@Transactional
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final BlockedDayRepository blockedDayRepository;
    private final BlockedTimeRangeRepository blockedTimeRangeRepository;
    private final CatalogServiceRepository catalogServiceRepository;
    private final ScheduleConfigRepository scheduleConfigRepository;
    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeAvailabilityConfigRepository availabilityRepository;
    private final SlotHoldRepository slotHoldRepository;
    private final ClientCancellationCounterService cancellationCounterService;
    private final LocalScheduleService localScheduleService;
    private final RefundCalculator refundCalculator;
    private final NotificationService notificationService;


    private final TelegramBotService telegramBotService;
    // Se inyecta lazy para romper el ciclo SlotHoldService -> AppointmentService.
    // Cuando se hagan TIDSG1-339 y TIDSG1-344 este @Lazy se puede quitar.
    private final SlotHoldService slotHoldService;

    @Value("${app.frontend.url:http://localhost:20000}")
    private String frontendUrl;

    public AppointmentService(
            AppointmentRepository appointmentRepository,
            BlockedDayRepository blockedDayRepository,
            BlockedTimeRangeRepository blockedTimeRangeRepository,
            CatalogServiceRepository catalogServiceRepository,
            ScheduleConfigRepository scheduleConfigRepository,
            UserRepository userRepository,
            EmployeeRepository employeeRepository,
            EmployeeAvailabilityConfigRepository availabilityRepository,
            SlotHoldRepository slotHoldRepository,
            ClientCancellationCounterService cancellationCounterService,
            LocalScheduleService localScheduleService,
            RefundCalculator refundCalculator,
            NotificationService notificationService,
            TelegramBotService telegramBotService,
            @Lazy SlotHoldService slotHoldService) {
        this.appointmentRepository = appointmentRepository;
        this.blockedDayRepository = blockedDayRepository;
        this.blockedTimeRangeRepository = blockedTimeRangeRepository;
        this.catalogServiceRepository = catalogServiceRepository;
        this.scheduleConfigRepository = scheduleConfigRepository;
        this.userRepository = userRepository;
        this.employeeRepository = employeeRepository;
        this.availabilityRepository = availabilityRepository;
        this.slotHoldRepository = slotHoldRepository;
        this.cancellationCounterService = cancellationCounterService;
        this.localScheduleService = localScheduleService;
        this.refundCalculator = refundCalculator;
        this.notificationService = notificationService;
        this.telegramBotService = telegramBotService;
        this.slotHoldService = slotHoldService;
    }

    public AppointmentDTO createAppointment(AppointmentCreateDTO dto) {
        User provider = getCurrentUser();
        return createAppointmentForProvider(provider, dto, true);
    }

    public AppointmentDTO createAppointmentForProvider(User provider, AppointmentCreateDTO dto) {
        return createAppointmentForProvider(provider, dto, false);
    }


    public AppointmentDTO createPublicAppointment(User provider, AppointmentCreateDTO dto, String holdToken) {
        SlotHold hold = validateHold(provider, holdToken, dto);
        AppointmentDTO appointment = createAppointmentForProvider(provider, dto, false);
        if (hold != null) {
            slotHoldRepository.delete(hold);
        }
        return appointment;
    }

    private SlotHold validateHold(User provider, String holdToken, AppointmentCreateDTO dto) {
        if (holdToken == null || holdToken.isBlank()) {
            return null;
        }
        SlotHold hold = slotHoldRepository.findByToken(holdToken)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.GONE,
                        "Tu reserva temporal venció. Elegí otro horario."));
        if (!hold.isActive(LocalDateTime.now())) {
            slotHoldRepository.delete(hold);
            throw new ResponseStatusException(HttpStatus.GONE, "Tu reserva temporal venció. Elegí otro horario.");
        }
        boolean matchesSlot = hold.getProvider().getId().equals(provider.getId())
                && hold.getCatalogService().getId().equals(dto.catalogServiceId())
                && hold.getDate().equals(dto.date())
                && hold.getStartTime().equals(dto.startTime());
        if (!matchesSlot) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La reserva temporal no coincide con el turno solicitado.");
        }
        return hold;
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

    public AppointmentDTO createAppointmentForProvider(User provider, AppointmentCreateDTO dto, boolean createdManually) {
        ZoneId zone = ZoneId.of("America/Argentina/Buenos_Aires");
        LocalDate today = ZonedDateTime.now(zone).toLocalDate();
        LocalTime now = ZonedDateTime.now(zone).toLocalTime();

        if (dto.date().isBefore(today) || (dto.date().isEqual(today) && dto.startTime().isBefore(now))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot create an appointment in the past.");
        }

        CatalogService service = catalogServiceRepository.findById(dto.catalogServiceId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found."));

        if (!service.getUser().getId().equals(provider.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "You can only create appointments for your own services.");
        }
        if (!service.getActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Service is not available.");
        }
        if (dto.clientEmail() == null && dto.clientPhone() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Client must have at least an email or phone number.");
        }

        localScheduleService.validateSlotWithinLocalHours(provider, dto.date(), dto.startTime(), service.getDurationMinutes());
        validateSlotWithinSchedule(service, dto.date(), dto.startTime(), service.getDurationMinutes());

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
            if (employee.getAssignedServices().stream()
                    .noneMatch(assigned -> assigned.getId().equals(service.getId()))) {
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

        boolean dayBlocked = blockedDayRepository.existsByProviderAndDateAndEmployeeIsNull(provider, dto.date())
                || (employee != null
                        && blockedDayRepository.existsByProviderAndDateAndEmployee(provider, dto.date(), employee));
        if (dayBlocked) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "This day is blocked and cannot receive new appointments.");
        }

        LocalTime endTime = dto.startTime().plusMinutes(service.getDurationMinutes());

        boolean overlapsBlockedRange = findApplicableTimeRanges(provider, dto.date(), employee).stream()
                .anyMatch(b -> b.getStartTime().isBefore(endTime) && b.getEndTime().isAfter(dto.startTime()));
        if (overlapsBlockedRange) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The selected slot falls in a blocked time range.");
        }

        boolean overlaps = employee != null
                ? appointmentRepository.existsOverlappingEmployeeSlot(provider, employee, dto.date(), dto.startTime(),
                        endTime)
                : appointmentRepository.existsOverlappingProviderSlot(provider, dto.date(), dto.startTime(), endTime);

        if (overlaps) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The selected slot is already taken.");
        }

        Appointment appointment = new Appointment(
                service, provider, employee, dto.date(),
                dto.startTime(), endTime,
                dto.clientName(), dto.clientLastName(), dto.clientEmail(), dto.clientPhone(),
                dto.internalNote(), createdManually);

        boolean isTransfer = "TRANSFER".equalsIgnoreCase(dto.paymentMethod());
        if (isTransfer) {
            appointment.setPaymentStatus("PENDING");
        } else if (dto.paymentStatus() != null) {
            appointment.setPaymentStatus(dto.paymentStatus());
        } else {
            appointment.setPaymentStatus("NONE");
        }

        if (dto.amountPaid() != null) {
            appointment.setAmountPaid(isTransfer ? java.math.BigDecimal.ZERO : dto.amountPaid());
        }
        if (dto.paymentMethod() != null) {
            appointment.setPaymentMethod(dto.paymentMethod());
        }

        appointment.setClientTelegramChatId(dto.telegramChatId());
        Appointment savedAppointment = appointmentRepository.save(appointment);

        String misTurnosLink = frontendUrl + "/mis-turnos";

        if (isTransfer) {
            try {
                java.math.BigDecimal declared = dto.amountPaid() == null ? java.math.BigDecimal.ZERO : dto.amountPaid();
                notificationService.notifyTransferPending(
                        provider.getId(),
                        savedAppointment.getId(),
                        savedAppointment.getClientName(),
                        savedAppointment.getClientLastName(),
                        service.getName(),
                        savedAppointment.getDate(),
                        savedAppointment.getStartTime(),
                        declared
                );
            } catch (Exception e) {
                System.err.println("Error notificando transfer pending al prestador: " + e.getMessage());
            }
            if (dto.telegramChatId() != null) {
                try { telegramBotService.sendTransferPendingNotice(dto.telegramChatId(), savedAppointment, misTurnosLink); }
                catch (Exception e) { System.err.println("Error TG pending: " + e.getMessage()); }
            }
        } else if (dto.telegramChatId() != null) {
            try {
                telegramBotService.sendAppointmentConfirmation(dto.telegramChatId(), savedAppointment, misTurnosLink);
            } catch (Exception e) {
                System.err.println("Error al enviar confirmación de Telegram: " + e.getMessage());
            }
        }

        return AppointmentDTO.from(savedAppointment);

    }


    public List<AppointmentDTO> getAppointmentsByDate(LocalDate date) {
        User provider = getCurrentUser();
        return appointmentRepository.findByProviderAndDate(provider, date)
                .stream().map(AppointmentDTO::from).toList();
    }

    public List<AppointmentDTO> getAppointmentsByRange(LocalDate from, LocalDate to) {
        User provider = getCurrentUser();
        return appointmentRepository.findByProviderAndDateBetween(provider, from, to)
                .stream().map(AppointmentDTO::from).toList();
    }


    public List<BlockedDayDetailDTO> getBlockedDayDetailsInRange(LocalDate from, LocalDate to) {
        User provider = getCurrentUser();
        return blockedDayRepository.findByProviderAndDateBetween(provider, from, to)
                .stream()
                .map(BlockedDayDetailDTO::from)
                .toList();
    }

    public List<String> getBlockedDaysInRange(LocalDate from, LocalDate to, Long employeeId) {
        User provider = getCurrentUser();
        return blockedDayRepository.findByProviderAndDateBetween(provider, from, to)
                .stream()
                .filter(b -> {
                    if (employeeId == null)
                        return b.getEmployee() == null;
                    return b.getEmployee() == null || b.getEmployee().getId().equals(employeeId);
                })
                .map(b -> b.getDate().toString())
                .distinct()
                .toList();
    }

    public BlockDayPreviewDTO previewBlockDay(LocalDate date, Long employeeId) {
        User provider = getCurrentUser();

        List<Appointment> appointments = appointmentRepository
                .findByProviderAndDate(provider, date)
                .stream()
                .filter(a -> !Boolean.TRUE.equals(a.getCancelled()))
                .filter(a -> employeeId == null || a.getEmployee().getId().equals(employeeId))
                .toList();

        boolean alreadyBlocked = employeeId == null
                ? blockedDayRepository.existsByProviderAndDateAndEmployeeIsNull(provider, date)
                : blockedDayRepository.findByProviderAndDateAndEmployee(
                        provider, date,
                        employeeRepository.findById(employeeId)
                                .orElseThrow(
                                        () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found.")))
                        .isPresent();

        List<String> names = appointments.stream()
                .map(Appointment::getClientName)
                .toList();

        return new BlockDayPreviewDTO(appointments.size(), names, alreadyBlocked);
    }

    @Transactional
    public BlockDayResultDTO blockDay(BlockDayDTO dto, boolean cancelExisting) {
        User provider = getCurrentUser();
        ZoneId zone = ZoneId.of("America/Argentina/Buenos_Aires");
        LocalDate today = ZonedDateTime.now(zone).toLocalDate();

        if (dto.date().isBefore(today)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot block past dates.");
        }

        Employee targetEmployee = null;
        if (dto.employeeId() != null) {
            targetEmployee = employeeRepository.findById(dto.employeeId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found"));
        }

        int cancelled = 0;
        int notified = 0;
        int failed = 0;

        if (cancelExisting) {
            final Employee filterEmployee = targetEmployee;
            List<Appointment> toCancel = appointmentRepository
                    .findByProviderAndDate(provider, dto.date())
                    .stream()
                    .filter(a -> !Boolean.TRUE.equals(a.getCancelled()))
                    .filter(a -> filterEmployee == null || a.getEmployee().getId().equals(filterEmployee.getId()))
                    .toList();

            String bookingUrl = provider.getPublicBookingUrl();

            for (Appointment appt : toCancel) {
                appt.setCancelled(true);
                appt.setCancellationReason(dto.reason() != null ? dto.reason() : "Day blocked.");
                appt.setCancelledAt(LocalDateTime.now());
                appt.setCancelledBy("PROVIDER");
                appointmentRepository.save(appt);
                cancellationCounterService.increment(appt.getProvider(), appt.getClientEmail(), "PROVIDER");
                cancelled++;

                if (notifyClientOfCancellation(appt, bookingUrl)) {
                    notified++;
                } else {
                    failed++;
                }
            }
        }

        final Employee scope = targetEmployee;
        List<BlockedTimeRange> redundantRanges = blockedTimeRangeRepository
                .findByProviderAndDate(provider, dto.date())
                .stream()
                .filter(b -> {
                    if (scope == null)
                        return b.getEmployee() == null;
                    return b.getEmployee() != null && b.getEmployee().getId().equals(scope.getId());
                })
                .toList();
        if (!redundantRanges.isEmpty()) {
            blockedTimeRangeRepository.deleteAll(redundantRanges);
        }

        blockedDayRepository.save(new BlockedDay(provider, dto.date(), dto.reason(), targetEmployee));

        return new BlockDayResultDTO(cancelled, notified, failed);
    }

    private boolean notifyClientOfCancellation(Appointment appointment, String bookingUrl) {
        if (appointment.getClientTelegramChatId() == null) return false;
        try {
            return telegramBotService.sendCancellationNotice(appointment.getClientTelegramChatId(), appointment, bookingUrl);
        } catch (Exception e) {
            System.err.println("Error al notificar la cancelación de jornada: " + e.getMessage());
            return false;
        }
    }

    @Transactional
    public BlockedTimeRangeDTO createBlockedTimeRange(BlockTimeRangeCreateDTO dto) {
        User provider = getCurrentUser();

        if (!dto.endTime().isAfter(dto.startTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "End time must be after start time.");
        }

        ZoneId zone = ZoneId.of("America/Argentina/Buenos_Aires");
        LocalDate today = ZonedDateTime.now(zone).toLocalDate();
        if (dto.date().isBefore(today)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot block past dates.");
        }
        if (dto.date().isEqual(today) && !dto.startTime().isAfter(ZonedDateTime.now(zone).toLocalTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot block a past time range.");
        }

        Employee targetEmployee = null;
        if (dto.employeeId() != null) {
            targetEmployee = employeeRepository.findById(dto.employeeId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found."));
            if (!targetEmployee.getUser().getId().equals(provider.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Employee does not belong to your account.");
            }
        }

        boolean dayBlockGlobal = blockedDayRepository.existsByProviderAndDateAndEmployeeIsNull(provider, dto.date());
        boolean dayBlockEmployee = targetEmployee != null
                && blockedDayRepository.existsByProviderAndDateAndEmployee(provider, dto.date(), targetEmployee);
        if (dayBlockGlobal || dayBlockEmployee) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe un bloqueo de día completo para este destinatario. Quitalo antes de agregar un rango.");
        }

        final Employee scope = targetEmployee;
        boolean overlapsExisting = blockedTimeRangeRepository.findByProviderAndDate(provider, dto.date()).stream()
                .filter(b -> {
                    if (scope == null)
                        return b.getEmployee() == null;
                    return b.getEmployee() != null && b.getEmployee().getId().equals(scope.getId());
                })
                .anyMatch(b -> b.getStartTime().isBefore(dto.endTime()) && b.getEndTime().isAfter(dto.startTime()));
        if (overlapsExisting) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe un bloqueo que se solapa con este horario para el mismo destinatario.");
        }

        BlockedTimeRange saved = blockedTimeRangeRepository.save(
                new BlockedTimeRange(provider, targetEmployee, dto.date(), dto.startTime(), dto.endTime(),
                        dto.reason()));
        return BlockedTimeRangeDTO.from(saved);
    }

    @Transactional
    public void deleteBlockedTimeRange(Long id) {
        User provider = getCurrentUser();
        BlockedTimeRange range = blockedTimeRangeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Blocked time range not found."));
        if (!range.getProvider().getId().equals(provider.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "You can only delete your own blocked time ranges.");
        }
        blockedTimeRangeRepository.delete(range);
    }

    public List<BlockedTimeRangeDTO> getBlockedTimeRangesInRange(LocalDate from, LocalDate to, Long employeeId) {
        User provider = getCurrentUser();
        return blockedTimeRangeRepository.findByProviderAndDateBetween(provider, from, to)
                .stream()
                .filter(b -> {
                    if (employeeId == null)
                        return true;
                    return b.getEmployee() == null || b.getEmployee().getId().equals(employeeId);
                })
                .map(BlockedTimeRangeDTO::from)
                .toList();
    }

    private List<BlockedTimeRange> findApplicableTimeRanges(User provider, LocalDate date, Employee employee) {
        return blockedTimeRangeRepository.findByProviderAndDate(provider, date)
                .stream()
                .filter(b -> b.getEmployee() == null
                        || (employee != null && b.getEmployee().getId().equals(employee.getId())))
                .toList();
    }

    public void unblockDay(LocalDate date, Long employeeId) {
        User provider = getCurrentUser();

        BlockedDay blocked;
        if (employeeId != null) {
            Employee employee = employeeRepository.findById(employeeId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found."));
            blocked = blockedDayRepository.findByProviderAndDateAndEmployee(provider, date, employee)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "This day is not blocked for the specified employee."));
        } else {
            blocked = blockedDayRepository.findByProviderAndDateAndEmployeeIsNull(provider, date)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "This day is not blocked."));
        }

        blockedDayRepository.delete(blocked);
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
        User provider = getCurrentUser();

        CatalogService service = catalogServiceRepository.findById(catalogServiceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found."));

        if (!service.getUser().getId().equals(provider.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only query your own services.");
        }

        return getAvailableSlotsInternal(provider, service, date, employeeId, null);
    }

    public Appointment getById(Long id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, 
                        "Appointment not found with id: " + id
                ));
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

            if (blockedDayRepository.existsByProviderAndDateAndEmployeeIsNull(provider, date)
                    || blockedDayRepository.existsByProviderAndDateAndEmployee(provider, date, employee)) {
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

            List<BlockedTimeRange> blockedRanges = findApplicableTimeRanges(provider, date, employee);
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
            if (blockedDayRepository.existsByProviderAndDateAndEmployeeIsNull(provider, date)) {
                return List.of();
            }

            List<Employee> activeEmployees = employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true);
            List<Employee> candidates = activeEmployees.stream()
                    .filter(e -> e.getAssignedServices().stream().anyMatch(s -> s.getId().equals(service.getId())))
                    .filter(e -> !blockedDayRepository.existsByProviderAndDateAndEmployee(provider, date, e))
                    .toList();

            List<BlockedTimeRange> allRanges = blockedTimeRangeRepository.findByProviderAndDate(provider, date);

            if (candidates.isEmpty()) {
                if (!activeEmployees.isEmpty())
                    return List.of();

                List<BlockedTimeRange> globalRanges = allRanges.stream()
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

    public boolean cancelAppointment(Long appointmentId, boolean notifyClient) {
        User provider = getCurrentUser();

        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found."));

        if (!appointment.getProvider().getId().equals(provider.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only cancel your own appointments.");
        }
        if (Boolean.TRUE.equals(appointment.getCancelled())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Appointment is already cancelled.");
        }

        ZoneId zone = ZoneId.of("America/Argentina/Buenos_Aires");
        LocalDate today = ZonedDateTime.now(zone).toLocalDate();
        LocalTime now = ZonedDateTime.now(zone).toLocalTime();
        boolean isPast = appointment.getDate().isBefore(today)
                || (appointment.getDate().isEqual(today) && appointment.getStartTime().isBefore(now));

        if (isPast) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot cancel a past appointment.");
        }

        LocalDateTime cancelMoment = LocalDateTime.now();
        appointment.setCancelled(true);
        appointment.setCancellationReason("cancelación del prestador");
        appointment.setCancelledAt(cancelMoment);
        appointment.setCancelledBy("PROVIDER");
        appointment.setRefundAmount(refundCalculator.calculate(appointment, cancelMoment));
        appointmentRepository.save(appointment);
        cancellationCounterService.increment(appointment.getProvider(), appointment.getClientEmail(), "PROVIDER");
        boolean notified = false;
        
        if (notifyClient && appointment.getClientTelegramChatId() != null) {
            try {
                String bookingUrl = provider.getPublicBookingUrl();
                notified = telegramBotService.sendCancellationNotice(appointment.getClientTelegramChatId(), appointment, bookingUrl);
            } catch (Exception e) {
                System.err.println("Error al enviar notificación de cancelación: " + e.getMessage());
            }
        }
        
        return notified;
    }

    @Transactional
    public AppointmentDTO updatePayment(Long id, AppointmentPaymentUpdateDTO dto) {
        Appointment a = appointmentRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found: " + id));

        if (dto.paymentStatus() != null)  a.setPaymentStatus(dto.paymentStatus());
        if (dto.amountPaid() != null)     a.setAmountPaid(dto.amountPaid());
        if (dto.paymentMethod() != null)  a.setPaymentMethod(dto.paymentMethod());

        if ("FULL_PAID".equals(dto.paymentStatus()) && dto.amountPaid() == null
                && a.getCatalogService() != null && a.getCatalogService().getPrice() != null) {
            a.setAmountPaid(a.getCatalogService().getPrice());
        }

        return AppointmentDTO.from(appointmentRepository.save(a));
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

    private boolean overlapsEmployeeBreak(EmployeeAvailabilityConfig empConfig, LocalTime startTime, int durationMinutes) {
        if (!Boolean.TRUE.equals(empConfig.getHasBreak())
                || empConfig.getBreakStartTime() == null
                || empConfig.getBreakEndTime() == null) {
            return false;
        }
        LocalTime endTime = startTime.plusMinutes(durationMinutes);
        return startTime.isBefore(empConfig.getBreakEndTime()) && endTime.isAfter(empConfig.getBreakStartTime());
    }

    private Employee autoAssignEmployee(User provider, CatalogService service, LocalDate date, LocalTime startTime,
            LocalTime endTime) {
        int dayOfWeek = date.getDayOfWeek().getValue();

        List<Appointment> allThatDay = appointmentRepository.findByProviderAndDate(provider, date);

        LocalDate weekStart = date.with(java.time.DayOfWeek.MONDAY);
        LocalDate weekEnd = date.with(java.time.DayOfWeek.SUNDAY);
        List<Appointment> allThatWeek = appointmentRepository.findByProviderAndDateBetween(provider, weekStart, weekEnd);

        List<SlotHold> activeHolds = slotHoldService.findActiveHolds(provider, date, null);

        List<Employee> candidates = employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true)
                .stream()
                .filter(e -> e.getAssignedServices().stream().anyMatch(s -> s.getId().equals(service.getId())))
                .filter(e -> !blockedDayRepository.existsByProviderAndDateAndEmployee(provider, date, e))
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

            boolean blockedByRange = findApplicableTimeRanges(provider, date, candidate).stream()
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

    private boolean hasActiveEmployees(User provider) {
        return !employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true).isEmpty();
    }

    private void validateSlotWithinSchedule(CatalogService service, LocalDate date, LocalTime startTime,
            int durationMinutes) {
        int dayOfWeek = date.getDayOfWeek().getValue();

        List<ScheduleConfig> configs = scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(service);
        ScheduleConfig config = configs.stream()
                .filter(c -> c.getDayOfWeek().equals(dayOfWeek))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "No schedule configured for this day."));

        if (!config.getActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The provider does not work on this day.");
        }

        LocalTime endTime = startTime.plusMinutes(durationMinutes);

        if (startTime.isBefore(config.getStartTime()) || endTime.isAfter(config.getEndTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The slot is outside the working hours.");
        }
    }

    private void validateSlotWithinEmployeeAvailability(Employee employee, LocalDate date, LocalTime startTime,
            int durationMinutes) {
        int dayOfWeek = date.getDayOfWeek().getValue();

        EmployeeAvailabilityConfig config = availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(employee)
                .stream()
                .filter(c -> c.getDayOfWeek().equals(dayOfWeek))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "No employee availability configured for this day."));

        if (!Boolean.TRUE.equals(config.getActive())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Employee is not available on this day.");
        }

        LocalTime endTime = startTime.plusMinutes(durationMinutes);

        if (startTime.isBefore(config.getStartTime()) || endTime.isAfter(config.getEndTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The slot is outside the employee availability.");
        }

        if (overlapsEmployeeBreak(config, startTime, durationMinutes)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The slot overlaps the employee's lunch break.");
        }
    }

    private User getCurrentUser() {
        JwtUserDetails userDetails = (JwtUserDetails) SecurityContextHolder.getContext().getAuthentication()
                .getPrincipal();
        return userRepository.findByUsername(userDetails.username())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

        public AppointmentDTO confirmTransfer(Long id) {
        User provider = getCurrentUser();
        Appointment a = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!a.getProvider().getId().equals(provider.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (Boolean.TRUE.equals(a.getCancelled())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Turno cancelado.");
        }
        if (!"TRANSFER".equalsIgnoreCase(a.getPaymentMethod())
                || !"PENDING".equalsIgnoreCase(a.getPaymentStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El turno no está pendiente por transferencia.");
        }

        var service = a.getCatalogService();
        java.math.BigDecimal price = service != null && service.getPrice() != null
                ? service.getPrice() : java.math.BigDecimal.ZERO;
        a.setAmountPaid(price);
        a.setPaymentStatus("FULL_PAID");
        appointmentRepository.save(a);

        try { notificationService.resolveTransferNotifications(a.getId()); } catch (Exception ignored) {}
        if (a.getClientTelegramChatId() != null) {
            try { telegramBotService.sendTransferConfirmedNotice(
                    a.getClientTelegramChatId(), a, frontendUrl + "/mis-turnos"); }
            catch (Exception e) { System.err.println("Error TG confirm: " + e.getMessage()); }
        }
        return AppointmentDTO.from(a);
    }

    public AppointmentDTO rejectTransfer(Long id, String reason) {
        User provider = getCurrentUser();
        Appointment a = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!a.getProvider().getId().equals(provider.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (Boolean.TRUE.equals(a.getCancelled())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Turno ya cancelado.");
        }
        if (!"TRANSFER".equalsIgnoreCase(a.getPaymentMethod())
                || !"PENDING".equalsIgnoreCase(a.getPaymentStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El turno no está pendiente por transferencia.");
        }
        String finalReason = (reason == null || reason.isBlank())
                ? "Transferencia no recibida" : reason;
        a.setCancelled(true);
        a.setCancelledAt(LocalDateTime.now());
        a.setCancelledBy("PROVIDER");
        a.setCancellationReason(finalReason);
        appointmentRepository.save(a);

        try { notificationService.resolveTransferNotifications(a.getId()); } catch (Exception ignored) {}
        if (a.getClientTelegramChatId() != null) {
            try {
                String slug = a.getProvider().getPublicBookingUrl();
                telegramBotService.sendTransferRejectedNotice(
                        a.getClientTelegramChatId(), a, finalReason,
                        slug != null ? slug : frontendUrl);
            } catch (Exception e) { System.err.println("Error TG reject: " + e.getMessage()); }
        }
        return AppointmentDTO.from(a);
    }

}

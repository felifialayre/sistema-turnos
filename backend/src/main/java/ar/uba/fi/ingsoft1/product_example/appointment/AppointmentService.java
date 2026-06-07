package ar.uba.fi.ingsoft1.product_example.appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.availability.LocalScheduleService;
import ar.uba.fi.ingsoft1.product_example.appointment.availability.SlotAvailabilityService;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.Block;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.BlockRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.SlotHold;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.SlotHoldRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.SlotHoldService;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.ClientCancellationCounterService;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.RefundCalculator;
import ar.uba.fi.ingsoft1.product_example.appointment.payment.AppointmentPaymentUpdateDTO;
import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;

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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import org.springframework.context.event.EventListener;
import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.event.CatalogServiceDeletedEvent;
import ar.uba.fi.ingsoft1.product_example.catalog.repository.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeAvailabilityConfigRepository;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.employee.entity.EmployeeAvailabilityConfig;
import ar.uba.fi.ingsoft1.product_example.notification.dto.AppointmentNotificationContext;
import ar.uba.fi.ingsoft1.product_example.notification.service.NotificationService;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfig;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfigRepository;
import ar.uba.fi.ingsoft1.product_example.telegram.notification.TelegramNotificationService;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.repository.UserRepository;

@Service
@Transactional
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final BlockRepository blockRepository;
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

    private final TelegramNotificationService telegramNotificationService;
    // Se inyecta lazy para romper el ciclo SlotHoldService -> AppointmentService.
    // Cuando se hagan TIDSG1-339 y TIDSG1-344 este @Lazy se puede quitar.
    private final SlotHoldService slotHoldService;
    private final CurrentUserResolver currentUserResolver;
    private final SlotAvailabilityService slotAvailabilityService;
    @Value("${app.frontend.url:http://localhost:20000}")
    private String frontendUrl;

    public AppointmentService(
            AppointmentRepository appointmentRepository,
            BlockRepository blockRepository,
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
            TelegramNotificationService telegramNotificationService,
            @Lazy SlotHoldService slotHoldService,
            CurrentUserResolver currentUserResolver,
            SlotAvailabilityService slotAvailabilityService) {
        this.appointmentRepository = appointmentRepository;
        this.blockRepository = blockRepository;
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
        this.telegramNotificationService = telegramNotificationService;
        this.slotHoldService = slotHoldService;
        this.currentUserResolver = currentUserResolver;
        this.slotAvailabilityService = slotAvailabilityService;
    }

    public AppointmentDTO createAppointment(AppointmentCreateDTO dto) {
        User provider = currentUserResolver.get();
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

        boolean dayBlocked = blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(provider, dto.date())
                || (employee != null
                        && blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployee(provider, dto.date(), employee));
        if (dayBlocked) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "This day is blocked and cannot receive new appointments.");
        }

        LocalTime endTime = dto.startTime().plusMinutes(service.getDurationMinutes());

        boolean overlapsBlockedRange = findApplicablePartialBlocks(provider, dto.date(), employee).stream()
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
                        new AppointmentNotificationContext(
                        provider.getId(),
                        savedAppointment.getId(),
                        savedAppointment.getClientName(),
                        savedAppointment.getClientLastName(),
                        service.getName(),
                        savedAppointment.getDate(),
                        savedAppointment.getStartTime(),
                        declared
                        )  
                );
            } catch (Exception e) {
                System.err.println("Error notificando transfer pending al prestador: " + e.getMessage());
            }
            if (dto.telegramChatId() != null) {
                try { telegramNotificationService.sendTransferPendingNotice(dto.telegramChatId(), savedAppointment, misTurnosLink); }
                catch (Exception e) { System.err.println("Error TG pending: " + e.getMessage()); }
            }
        } else if (dto.telegramChatId() != null) {
            try {
                telegramNotificationService.sendAppointmentConfirmation(dto.telegramChatId(), savedAppointment, misTurnosLink);
            } catch (Exception e) {
                System.err.println("Error al enviar confirmación de Telegram: " + e.getMessage());
            }
        }

        return AppointmentDTO.from(savedAppointment);

    }


    public List<AppointmentDTO> getAppointmentsByDate(LocalDate date) {
        User provider = currentUserResolver.get();
        return appointmentRepository.findByProviderAndDate(provider, date)
                .stream().map(AppointmentDTO::from).toList();
    }

    public List<AppointmentDTO> getAppointmentsByRange(LocalDate from, LocalDate to) {
        User provider = currentUserResolver.get();
        return appointmentRepository.findByProviderAndDateBetween(provider, from, to)
                .stream().map(AppointmentDTO::from).toList();
    }


    private List<Block> findApplicablePartialBlocks(User provider, LocalDate date, Employee employee) {
        return blockRepository.findByProviderAndDate(provider, date)
                .stream()
                .filter(b -> !b.isFullDay())
                .filter(b -> b.getEmployee() == null
                        || (employee != null && b.getEmployee().getId().equals(employee.getId())))
                .toList();
    }

    public List<String> getAvailableSlotsForProvider(User provider, Long catalogServiceId, LocalDate date, Long employeeId) {
        return slotAvailabilityService.getAvailableSlotsForProvider(provider, catalogServiceId, date, employeeId);
    }

    public List<String> getAvailableSlotsForProvider(User provider, Long catalogServiceId, LocalDate date,
            Long employeeId, String excludeHoldToken) {
        return slotAvailabilityService.getAvailableSlotsForProvider(provider, catalogServiceId, date, employeeId, excludeHoldToken);
    }

    public List<String> getAvailableSlots(Long catalogServiceId, LocalDate date, Long employeeId) {
        return slotAvailabilityService.getAvailableSlots(catalogServiceId, date, employeeId);
    }

    public Appointment getById(Long id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, 
                        "Appointment not found with id: " + id
                ));
    }

    public boolean cancelAppointment(Long appointmentId, boolean notifyClient) {
        User provider = currentUserResolver.get();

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
                notified = telegramNotificationService.sendCancellationNotice(appointment.getClientTelegramChatId(), appointment, bookingUrl);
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

            boolean blockedByRange = findApplicablePartialBlocks(provider, date, candidate).stream()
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

        public AppointmentDTO confirmTransfer(Long id) {
        User provider = currentUserResolver.get();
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
            try { telegramNotificationService.sendTransferConfirmedNotice(
                    a.getClientTelegramChatId(), a, frontendUrl + "/mis-turnos"); }
            catch (Exception e) { System.err.println("Error TG confirm: " + e.getMessage()); }
        }
        return AppointmentDTO.from(a);
    }

    public AppointmentDTO rejectTransfer(Long id, String reason) {
        User provider = currentUserResolver.get();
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
                telegramNotificationService.sendTransferRejectedNotice(
                        a.getClientTelegramChatId(), a, finalReason,
                        slug != null ? slug : frontendUrl);
            } catch (Exception e) { System.err.println("Error TG reject: " + e.getMessage()); }
        }
        return AppointmentDTO.from(a);
    }

    @EventListener
    public void handleCatalogServiceDeleted(CatalogServiceDeletedEvent event) {
        List<Appointment> turnosCancelados = appointmentRepository.findByCatalogServiceAndCancelledTrue(event.getCatalogService());
        turnosCancelados.forEach(turno -> turno.setCatalogService(null));
        appointmentRepository.saveAll(turnosCancelados);
    }
}

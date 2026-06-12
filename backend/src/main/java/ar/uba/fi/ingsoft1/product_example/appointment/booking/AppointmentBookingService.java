package ar.uba.fi.ingsoft1.product_example.appointment.booking;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentCreateDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.PaymentMethod;
import ar.uba.fi.ingsoft1.product_example.appointment.PaymentStatus;
import ar.uba.fi.ingsoft1.product_example.appointment.availability.LocalScheduleService;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.Block;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.BlockRepository;
import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.repository.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.employee.entity.EmployeeAvailabilityConfig;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeAvailabilityConfigRepository;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.notification.dto.AppointmentNotificationContext;
import ar.uba.fi.ingsoft1.product_example.notification.service.NotificationService;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfig;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfigRepository;
import ar.uba.fi.ingsoft1.product_example.payment.PaymentResultStatus;
import ar.uba.fi.ingsoft1.product_example.payment.dto.PaymentResult;
import ar.uba.fi.ingsoft1.product_example.payment.strategy.PaymentStrategyFactory;
import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;
import ar.uba.fi.ingsoft1.product_example.telegram.notification.TelegramNotificationService;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;

@Service
@Transactional
public class AppointmentBookingService {

    private final AppointmentRepository appointmentRepository;
    private final BlockRepository blockRepository;
    private final CatalogServiceRepository catalogServiceRepository;
    private final ScheduleConfigRepository scheduleConfigRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeAvailabilityConfigRepository availabilityRepository;
    private final SlotHoldRepository slotHoldRepository;
    private final LocalScheduleService localScheduleService;
    private final NotificationService notificationService;
    private final TelegramNotificationService telegramNotificationService;
    private final EmployeeAssignmentService employeeAssignmentService;
    private final CurrentUserResolver currentUserResolver;
    private final PaymentStrategyFactory paymentStrategyFactory;

    @Value("${app.frontend.url:http://localhost:20000}")
    private String frontendUrl;

    public AppointmentBookingService(
            AppointmentRepository appointmentRepository,
            BlockRepository blockRepository,
            CatalogServiceRepository catalogServiceRepository,
            ScheduleConfigRepository scheduleConfigRepository,
            EmployeeRepository employeeRepository,
            EmployeeAvailabilityConfigRepository availabilityRepository,
            SlotHoldRepository slotHoldRepository,
            LocalScheduleService localScheduleService,
            NotificationService notificationService,
            TelegramNotificationService telegramNotificationService,
            EmployeeAssignmentService employeeAssignmentService,
            CurrentUserResolver currentUserResolver,
            PaymentStrategyFactory paymentStrategyFactory) {
        this.appointmentRepository = appointmentRepository;
        this.blockRepository = blockRepository;
        this.catalogServiceRepository = catalogServiceRepository;
        this.scheduleConfigRepository = scheduleConfigRepository;
        this.employeeRepository = employeeRepository;
        this.availabilityRepository = availabilityRepository;
        this.slotHoldRepository = slotHoldRepository;
        this.localScheduleService = localScheduleService;
        this.notificationService = notificationService;
        this.telegramNotificationService = telegramNotificationService;
        this.employeeAssignmentService = employeeAssignmentService;
        this.currentUserResolver = currentUserResolver;
        this.paymentStrategyFactory = paymentStrategyFactory;
    }

    public AppointmentDTO createAppointment(AppointmentCreateDTO dto) {
        User provider = currentUserResolver.getCurrentUser();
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

    public AppointmentDTO createAppointmentForProvider(User provider, AppointmentCreateDTO dto, boolean createdManually) {
        ZoneId zone = ZoneId.of("America/Argentina/Buenos_Aires");
        LocalDate today = ZonedDateTime.now(zone).toLocalDate();
        LocalTime now = ZonedDateTime.now(zone).toLocalTime();

        if (dto.date().isBefore(today) || (dto.date().isEqual(today) && dto.startTime().isBefore(now))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se puede crear un turno en el pasado.");
        }

        CatalogService service = catalogServiceRepository.findById(dto.catalogServiceId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Servicio no encontrado."));

        if (!service.getUser().getId().equals(provider.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Solo podés crear turnos para tus propios servicios.");
        }
        if (!service.getActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El servicio no está disponible.");
        }
        if (dto.clientEmail() == null && dto.clientPhone() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El cliente debe tener al menos un email o un teléfono.");
        }

        localScheduleService.validateSlotWithinLocalHours(provider, dto.date(), dto.startTime(), service.getDurationMinutes());
        validateSlotWithinSchedule(service, dto.date(), dto.startTime(), service.getDurationMinutes());

        Employee employee = null;
        if (dto.employeeId() != null) {
            employee = employeeRepository.findById(dto.employeeId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Empleado no encontrado."));
            if (!employee.getUser().getId().equals(provider.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "El empleado no pertenece a tu cuenta.");
            }
            if (!employee.getActive() || employee.getDeleted()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El empleado no está disponible.");
            }
            if (employee.getAssignedServices().stream()
                    .noneMatch(assigned -> assigned.getId().equals(service.getId()))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El empleado no está asignado a este servicio.");
            }
            validateSlotWithinEmployeeAvailability(employee, dto.date(), dto.startTime(), service.getDurationMinutes());
        } else {
            LocalTime endTime = dto.startTime().plusMinutes(service.getDurationMinutes());
            employee = employeeAssignmentService.autoAssignEmployee(provider, service, dto.date(), dto.startTime(), endTime);
            if (employee == null && employeeAssignmentService.hasActiveEmployees(provider)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No hay ningún empleado disponible para este horario.");
            }
        }

        boolean dayBlocked = blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(provider, dto.date())
                || (employee != null
                        && blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployee(provider, dto.date(), employee));
        if (dayBlocked) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Este día está bloqueado y no puede recibir nuevos turnos.");
        }

        LocalTime endTime = dto.startTime().plusMinutes(service.getDurationMinutes());

        boolean overlapsBlockedRange = Block.applicablePartial(blockRepository.findByProviderAndDate(provider, dto.date()), employee).stream()
                .anyMatch(b -> b.getStartTime().isBefore(endTime) && b.getEndTime().isAfter(dto.startTime()));
        if (overlapsBlockedRange) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El horario seleccionado cae en un rango bloqueado.");
        }

        boolean overlaps = employee != null
                ? appointmentRepository.existsOverlappingEmployeeSlot(provider, employee, dto.date(), dto.startTime(),
                        endTime)
                : appointmentRepository.existsOverlappingProviderSlot(provider, dto.date(), dto.startTime(), endTime);

        if (overlaps) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El horario seleccionado ya está ocupado.");
        }

        Appointment appointment = new Appointment(
                service, provider, employee, dto.date(),
                dto.startTime(), endTime,
                dto.clientName(), dto.clientLastName(), dto.clientEmail(), dto.clientPhone(),
                dto.internalNote(), createdManually);

        PaymentResult paymentResult = null;
        if (dto.paymentMethod() != null) {
            paymentResult = paymentStrategyFactory
                    .getStrategy(dto.paymentMethod().name())
                    .process(dto.amountPaid() == null ? BigDecimal.ZERO : dto.amountPaid(), null, dto.paymentMethod().name());
        }

        boolean isPending = paymentResult != null && paymentResult.status() == PaymentResultStatus.PENDING;

        if (isPending) {
            appointment.setPaymentStatus(PaymentStatus.PENDING);
        } else if (dto.paymentStatus() != null) {
            appointment.setPaymentStatus(dto.paymentStatus());
        } else {
            appointment.setPaymentStatus(PaymentStatus.NONE);
        }

        if (dto.amountPaid() != null) {
            appointment.setAmountPaid(isPending ? BigDecimal.ZERO : dto.amountPaid());
        }
        if (dto.paymentMethod() != null) {
            appointment.setPaymentMethod(dto.paymentMethod());
        }

        appointment.setClientTelegramChatId(dto.telegramChatId());
        Appointment savedAppointment = appointmentRepository.save(appointment);

        String misTurnosLink = frontendUrl + "/mis-turnos";

        if (isPending) {
            try {
                BigDecimal declared = dto.amountPaid() == null ? BigDecimal.ZERO : dto.amountPaid();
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

    private void validateSlotWithinSchedule(CatalogService service, LocalDate date, LocalTime startTime,
            int durationMinutes) {
        int dayOfWeek = date.getDayOfWeek().getValue();

        List<ScheduleConfig> configs = scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(service);
        ScheduleConfig config = configs.stream()
                .filter(c -> c.getDayOfWeek().equals(dayOfWeek))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "No hay horario configurado para este día."));

        if (!config.getActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El prestador no atiende este día.");
        }

        LocalTime endTime = startTime.plusMinutes(durationMinutes);

        if (startTime.isBefore(config.getStartTime()) || endTime.isAfter(config.getEndTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El horario está fuera del horario de atención.");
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
                        "No hay disponibilidad del empleado configurada para este día."));

        if (!Boolean.TRUE.equals(config.getActive())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El empleado no está disponible este día.");
        }

        LocalTime endTime = startTime.plusMinutes(durationMinutes);

        if (startTime.isBefore(config.getStartTime()) || endTime.isAfter(config.getEndTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El horario está fuera de la disponibilidad del empleado.");
        }

        if (config.overlapsBreak(startTime, durationMinutes)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El horario se superpone con el descanso del empleado.");
        }
    }
}

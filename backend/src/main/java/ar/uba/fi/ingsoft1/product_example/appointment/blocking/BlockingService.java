package ar.uba.fi.ingsoft1.product_example.appointment.blocking;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.CancellationActor;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.ClientCancellationCounterService;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;
import ar.uba.fi.ingsoft1.product_example.telegram.notification.TelegramNotificationService;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import lombok.RequiredArgsConstructor;

@Service
@Transactional
@RequiredArgsConstructor
public class BlockingService {

    private static final ZoneId ZONE = ZoneId.of("America/Argentina/Buenos_Aires");

    private final BlockRepository blockRepository;
    private final EmployeeRepository employeeRepository;
    private final AppointmentRepository appointmentRepository;
    private final ClientCancellationCounterService cancellationCounterService;
    private final TelegramNotificationService telegramNotificationService;
    private final CurrentUserResolver currentUserResolver;

    public List<BlockDTO> getBlocksInRange(LocalDate from, LocalDate to, Long employeeId) {
        User provider = currentUserResolver.getCurrentUser();
        return blockRepository.findByProviderAndDateBetween(provider, from, to)
                .stream()
                .filter(b -> matchesScope(b, employeeId))
                .map(BlockDTO::from)
                .toList();
    }

    public BlockPreviewDTO previewBlock(LocalDate date, Long employeeId) {
        User provider = currentUserResolver.getCurrentUser();
        Employee employee = resolveEmployee(provider, employeeId);

        List<Appointment> appointments = appointmentRepository
                .findByProviderAndDate(provider, date)
                .stream()
                .filter(a -> !Boolean.TRUE.equals(a.getCancelled()))
                .filter(a -> employee == null
                        || (a.getEmployee() != null && a.getEmployee().getId().equals(employee.getId())))
                .toList();

        boolean alreadyBlocked = hasFullDayBlock(provider, date, employee);

        List<String> names = appointments.stream()
                .map(Appointment::getClientName)
                .toList();

        return new BlockPreviewDTO(appointments.size(), names, alreadyBlocked);
    }

    public BlockResultDTO createBlock(BlockCreateDTO dto, boolean cancelExisting) {
        User provider = currentUserResolver.getCurrentUser();
        Employee targetEmployee = resolveEmployee(provider, dto.employeeId());

        return dto.isFullDay()
                ? createFullDayBlock(provider, targetEmployee, dto, cancelExisting)
                : createTimeRangeBlock(provider, targetEmployee, dto);
    }

    public void deleteBlock(Long id) {
        User provider = currentUserResolver.getCurrentUser();
        Block block = blockRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bloqueo no encontrado."));
        if (!block.getProvider().getId().equals(provider.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo podés eliminar tus propios bloqueos.");
        }
        blockRepository.delete(block);
    }

    private BlockResultDTO createFullDayBlock(User provider, Employee targetEmployee, BlockCreateDTO dto,
            boolean cancelExisting) {
        LocalDate today = ZonedDateTime.now(ZONE).toLocalDate();
        if (dto.date().isBefore(today)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se pueden bloquear fechas pasadas.");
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
                    .filter(a -> filterEmployee == null
                            || (a.getEmployee() != null && a.getEmployee().getId().equals(filterEmployee.getId())))
                    .toList();

            String bookingUrl = provider.getPublicBookingUrl();

            for (Appointment appt : toCancel) {
                appt.setCancelled(true);
                appt.setCancellationReason(dto.reason() != null ? dto.reason() : "Día bloqueado.");
                appt.setCancelledAt(LocalDateTime.now());
                appt.setCancelledBy(CancellationActor.PROVIDER);
                appointmentRepository.save(appt);
                cancellationCounterService.increment(appt.getProvider(), appt.getClientEmail(), CancellationActor.PROVIDER);
                cancelled++;

                if (notifyClientOfCancellation(appt, bookingUrl)) {
                    notified++;
                } else {
                    failed++;
                }
            }
        }

        List<Block> redundant = blockRepository.findByProviderAndDate(provider, dto.date())
                .stream()
                .filter(b -> sameScope(b, targetEmployee))
                .toList();
        if (!redundant.isEmpty()) {
            blockRepository.deleteAll(redundant);
        }

        blockRepository.save(new Block(provider, targetEmployee, dto.date(), null, null, dto.reason()));

        return new BlockResultDTO(cancelled, notified, failed);
    }

    private BlockResultDTO createTimeRangeBlock(User provider, Employee targetEmployee, BlockCreateDTO dto) {
        if (dto.startTime() == null || dto.endTime() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La hora de inicio y de fin son obligatorias.");
        }
        if (!dto.endTime().isAfter(dto.startTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La hora de fin debe ser posterior a la de inicio.");
        }

        ZonedDateTime now = ZonedDateTime.now(ZONE);
        LocalDate today = now.toLocalDate();
        if (dto.date().isBefore(today)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se pueden bloquear fechas pasadas.");
        }
        if (dto.date().isEqual(today) && !dto.startTime().isAfter(now.toLocalTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se puede bloquear un rango horario pasado.");
        }

        if (hasFullDayBlock(provider, dto.date(), targetEmployee)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe un bloqueo de día completo para este destinatario. Quitalo antes de agregar un rango.");
        }

        boolean overlapsExisting = blockRepository.findByProviderAndDate(provider, dto.date()).stream()
                .filter(b -> !b.isFullDay())
                .filter(b -> sameScope(b, targetEmployee))
                .anyMatch(b -> b.getStartTime().isBefore(dto.endTime()) && b.getEndTime().isAfter(dto.startTime()));
        if (overlapsExisting) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe un bloqueo que se solapa con este horario para el mismo destinatario.");
        }

        blockRepository.save(new Block(provider, targetEmployee, dto.date(),
                dto.startTime(), dto.endTime(), dto.reason()));

        return new BlockResultDTO(0, 0, 0);
    }

    private boolean hasFullDayBlock(User provider, LocalDate date, Employee employee) {
        if (blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(provider, date)) {
            return true;
        }
        return employee != null
                && blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployee(provider, date, employee);
    }

    private Employee resolveEmployee(User provider, Long employeeId) {
        if (employeeId == null) {
            return null;
        }
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Empleado no encontrado."));
        if (!employee.getUser().getId().equals(provider.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "El empleado no pertenece a tu cuenta.");
        }
        return employee;
    }

    private boolean matchesScope(Block block, Long employeeId) {
        if (employeeId == null) {
            return true;
        }
        return block.getEmployee() == null || block.getEmployee().getId().equals(employeeId);
    }

    private boolean sameScope(Block block, Employee employee) {
        if (employee == null) {
            return block.getEmployee() == null;
        }
        return block.getEmployee() != null && block.getEmployee().getId().equals(employee.getId());
    }

    private boolean notifyClientOfCancellation(Appointment appointment, String bookingUrl) {
        if (appointment.getClientTelegramChatId() == null) {
            return false;
        }
        try {
            return telegramNotificationService.sendCancellationNotice(
                    appointment.getClientTelegramChatId(), appointment, bookingUrl);
        } catch (Exception e) {
            System.err.println("Error al notificar la cancelación de jornada: " + e.getMessage());
            return false;
        }
    }
}

package ar.uba.fi.ingsoft1.product_example.appointment.blocking.day;
import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.timerange.BlockedTimeRange;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.timerange.BlockedTimeRangeRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.ClientCancellationCounterService;
import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.telegram.notification.TelegramNotificationService;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import lombok.RequiredArgsConstructor;

@Service
@Transactional
@RequiredArgsConstructor
public class BlockedDayService {

    private final BlockedDayRepository blockedDayRepository;
    private final BlockedTimeRangeRepository blockedTimeRangeRepository;
    private final EmployeeRepository employeeRepository;
    private final AppointmentRepository appointmentRepository;
    private final ClientCancellationCounterService cancellationCounterService;
    private final TelegramNotificationService telegramNotificationService;
    private final CurrentUserResolver currentUserResolver;

    public List<BlockedDayDetailDTO> getBlockedDayDetailsInRange(LocalDate from, LocalDate to) {
        User provider = currentUserResolver.get();
        return blockedDayRepository.findByProviderAndDateBetween(provider, from, to)
                .stream()
                .map(BlockedDayDetailDTO::from)
                .toList();
    }

    public List<String> getBlockedDaysInRange(LocalDate from, LocalDate to, Long employeeId) {
        User provider = currentUserResolver.get();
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
        User provider = currentUserResolver.get();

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
        User provider = currentUserResolver.get();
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

    public void unblockDay(LocalDate date, Long employeeId) {
        User provider = currentUserResolver.get();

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

    private boolean notifyClientOfCancellation(Appointment appointment, String bookingUrl) {
        if (appointment.getClientTelegramChatId() == null) return false;
        try {
            return telegramNotificationService.sendCancellationNotice(appointment.getClientTelegramChatId(), appointment, bookingUrl);
        } catch (Exception e) {
            System.err.println("Error al notificar la cancelación de jornada: " + e.getMessage());
            return false;
        }
    }
}

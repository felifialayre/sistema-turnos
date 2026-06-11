package ar.uba.fi.ingsoft1.product_example.appointment.cancellation.client;
import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.CancellationActor;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.ClientCancellationCounterService;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.RefundCalculator;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.notification.dto.AppointmentNotificationContext;
import ar.uba.fi.ingsoft1.product_example.notification.service.NotificationService;
import ar.uba.fi.ingsoft1.product_example.shared.PageResponse;
import lombok.RequiredArgsConstructor;

@Service
@Transactional
@RequiredArgsConstructor
public class ClientAppointmentService {

    private static final int CANCEL_MIN_HOURS = 2;
    private static final ZoneId ZONE = ZoneId.of("America/Argentina/Buenos_Aires");

    private final AppointmentRepository appointmentRepository;
    private final NotificationService notificationService;
    private final ClientCancellationCounterService cancellationCounterService;
    private final RefundCalculator refundCalculator;

    @Transactional(readOnly = true)
    public PageResponse<AppointmentDTO> getMyAppointments(int page, int size) {
        String email = getCurrentEmail();
        LocalDateTime now = LocalDateTime.now();
        List<AppointmentDTO> allItems = appointmentRepository
                .findByClientEmailOrderByDateDescStartTimeDesc(email)
                .stream()
                .map(a -> AppointmentDTO.from(a, refundCalculator, now))
                .toList();

        long totalElements = allItems.size();
        int startIdx = page * size;
        int endIdx = Math.min(startIdx + size, allItems.size());

        List<AppointmentDTO> pageContent = allItems.subList(startIdx, endIdx);
        return PageResponse.of(pageContent, page, size, totalElements);
    }

    public void cancelAppointment(Long id) {
        String email = getCurrentEmail();
        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        if (!email.equalsIgnoreCase(appointment.getClientEmail())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (Boolean.TRUE.equals(appointment.getCancelled())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El turno ya está cancelado.");
        }

        ZonedDateTime nowZoned = ZonedDateTime.now(ZONE);
        ZonedDateTime appointmentStart = appointment.getDate()
                .atTime(appointment.getStartTime())
                .atZone(ZONE);
        if (!appointmentStart.isAfter(nowZoned)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "No podés cancelar un turno que ya empezó.");
        }
        if (appointmentStart.minusHours(CANCEL_MIN_HOURS).isBefore(nowZoned)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Solo podés cancelar hasta " + CANCEL_MIN_HOURS + " horas antes del turno.");
        }

        LocalDateTime cancelMoment = LocalDateTime.now();
        appointment.setCancelled(true);
        appointment.setCancellationReason("Cancelado por el cliente");
        appointment.setCancelledAt(cancelMoment);
        appointment.setCancelledBy(CancellationActor.CLIENT);
        appointment.setRefundAmount(refundCalculator.calculate(appointment, cancelMoment));
        appointmentRepository.save(appointment);

        cancellationCounterService.increment(
                appointment.getProvider(),
                appointment.getClientEmail(),
                CancellationActor.CLIENT
        );

        notifyProvider(appointment);
    }

    private void notifyProvider(Appointment appointment) {
        try {
            Long providerId = appointment.getProvider() != null ? appointment.getProvider().getId() : null;
            if (providerId == null) return;
            String serviceName = appointment.getCatalogService() != null
                    ? appointment.getCatalogService().getName()
                    : null;
            notificationService.notifyAppointmentCancelledByClient(
                providerId,
                appointment.getClientName(),
                appointment.getClientLastName(),
                serviceName,
                appointment.getDate(),
                appointment.getStartTime()
            );
        } catch (Exception e) {
            System.err.println("Error al notificar la cancelación al prestador: " + e.getMessage());
        }
    }

    private String getCurrentEmail() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof JwtUserDetails jwtUser) {
            return jwtUser.username();
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    }
}

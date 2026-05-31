package ar.uba.fi.ingsoft1.product_example.appointment;

import ar.uba.fi.ingsoft1.product_example.shared.PageResponse;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.notification.NotificationService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/client")
@Tag(name = "6 - Client")
@RequiredArgsConstructor
public class ClientAppointmentController {

    private final AppointmentRepository appointmentRepository;
    private final NotificationService notificationService;
    private final ClientCancellationCounterService cancellationCounterService;

    @Transactional(readOnly = true)
    @GetMapping("/appointments")
    public PageResponse<AppointmentDTO> getMyAppointments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sort
    ) {
        String email = getCurrentEmail();
        List<AppointmentDTO> allItems = appointmentRepository.findByClientEmailOrderByDateDescStartTimeDesc(email)
                .stream()
                .map(AppointmentDTO::from)
                .toList();

        long totalElements = allItems.size();
        int startIdx = page * size;
        int endIdx = Math.min(startIdx + size, allItems.size());

        List<AppointmentDTO> pageContent = allItems.subList(startIdx, endIdx);
        return PageResponse.of(pageContent, page, size, totalElements);
    }

    @Transactional
    @DeleteMapping("/appointments/{id}")
    public ResponseEntity<Void> cancelAppointment(@PathVariable Long id) {
        String email = getCurrentEmail();
        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!email.equalsIgnoreCase(appointment.getClientEmail())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (Boolean.TRUE.equals(appointment.getCancelled())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El turno ya está cancelado.");
        }

        ZonedDateTime nowZoned = ZonedDateTime.now(ZoneId.of("America/Argentina/Buenos_Aires"));
        ZonedDateTime appointmentStart = appointment.getDate()
                .atTime(appointment.getStartTime())
                .atZone(nowZoned.getZone());
        if (!appointmentStart.isAfter(nowZoned)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "No podés cancelar un turno que ya empezó.");
        }
        if (appointmentStart.minusHours(2).isBefore(nowZoned)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Solo podés cancelar hasta 2 horas antes del turno.");
        }

        appointment.setCancelled(true);
        appointment.setCancellationReason("Cancelado por el cliente");
        appointment.setCancelledAt(java.time.LocalDateTime.now());
        appointment.setCancelledBy("CLIENT");
        appointmentRepository.save(appointment);

        cancellationCounterService.increment(
                appointment.getProvider(),
                appointment.getClientEmail(),
                "CLIENT"
        );

        notifyProvider(appointment);

        return ResponseEntity.noContent().build();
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

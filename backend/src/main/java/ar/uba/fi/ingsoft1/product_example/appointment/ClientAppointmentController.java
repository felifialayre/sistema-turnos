package ar.uba.fi.ingsoft1.product_example.appointment;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/client")
@Tag(name = "6 - Client")
@RequiredArgsConstructor
public class ClientAppointmentController {

    private final AppointmentRepository appointmentRepository;

    @Transactional(readOnly = true)
    @GetMapping("/appointments")
    public List<AppointmentDTO> getMyAppointments() {
        String email = getCurrentEmail();
        return appointmentRepository.findByClientEmailOrderByDateDescStartTimeDesc(email)
                .stream()
                .map(AppointmentDTO::from)
                .toList();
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
        appointment.setCancelled(true);
        appointment.setCancellationReason("Cancelado por el cliente");
        appointmentRepository.save(appointment);
        return ResponseEntity.noContent().build();
    }

    private String getCurrentEmail() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof JwtUserDetails jwtUser) {
            return jwtUser.username();
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    }
}
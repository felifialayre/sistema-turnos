package ar.uba.fi.ingsoft1.product_example.appointment;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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

    private String getCurrentEmail() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof JwtUserDetails jwtUser) {
            return jwtUser.username();
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    }
}
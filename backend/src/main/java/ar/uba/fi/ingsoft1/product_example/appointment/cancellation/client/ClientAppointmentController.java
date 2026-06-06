package ar.uba.fi.ingsoft1.product_example.appointment.cancellation.client;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentDTO;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import ar.uba.fi.ingsoft1.product_example.shared.PageResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/client")
@Tag(name = "6 - Client")
@RequiredArgsConstructor
public class ClientAppointmentController {

    private final ClientAppointmentService clientAppointmentService;

    @GetMapping("/appointments")
    public PageResponse<AppointmentDTO> getMyAppointments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sort
    ) {
        return clientAppointmentService.getMyAppointments(page, size);
    }

    @DeleteMapping("/appointments/{id}")
    public ResponseEntity<Void> cancelAppointment(@PathVariable Long id) {
        clientAppointmentService.cancelAppointment(id);
        return ResponseEntity.noContent().build();
    }
}

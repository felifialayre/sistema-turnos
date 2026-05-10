package ar.uba.fi.ingsoft1.product_example.appointment;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/appointments")
@Tag(name = "5 - Appointments")
@RequiredArgsConstructor
class AppointmentRestController {

    private final AppointmentService appointmentService;

    @PostMapping(produces = "application/json")
    @Operation(summary = "Create a manual appointment for a walk-in client")
    ResponseEntity<AppointmentDTO> create(@Valid @NonNull @RequestBody AppointmentCreateDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(appointmentService.createAppointment(dto));
    }

    @GetMapping(produces = "application/json")
    @Operation(summary = "Get appointments by date")
    ResponseEntity<List<AppointmentDTO>> getByDate(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(appointmentService.getAppointmentsByDate(date));
    }

    @GetMapping("/range")
    @Operation(summary = "Get appointments within a date range")
    ResponseEntity<List<AppointmentDTO>> getByRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(appointmentService.getAppointmentsByRange(from, to));
    }

    @GetMapping("/available-slots")
    @Operation(summary = "Get available time slots for a service on a given date")
    ResponseEntity<List<String>> getAvailableSlots(
            @RequestParam Long serviceId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false, defaultValue = "false") boolean providerOnly) {
        return ResponseEntity.ok(appointmentService.getAvailableSlots(serviceId, date, employeeId, providerOnly));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Cancel an appointment (gestor cancels a client's slot)")
    ResponseEntity<Void> cancel(@PathVariable Long id) {
        appointmentService.cancelAppointment(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/block-day/preview")
    @Operation(summary = "Preview how many appointments would be affected by blocking a full day")
    ResponseEntity<BlockDayPreviewDTO> previewBlockDay(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(appointmentService.previewBlockDay(date));
    }

    @PostMapping("/block-day")
    @Operation(summary = "Block a full day and cancel all its active appointments")
    ResponseEntity<Void> blockDay(@Valid @RequestBody BlockDayDTO dto) {
        appointmentService.blockDay(dto);
        return ResponseEntity.noContent().build();
    }
}

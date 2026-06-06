package ar.uba.fi.ingsoft1.product_example.appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.day.BlockDayDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.day.BlockDayPreviewDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.day.BlockDayResultDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.day.BlockedDayDetailDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.day.BlockedDayService;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.timerange.BlockTimeRangeCreateDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.timerange.BlockedTimeRangeDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.payment.AppointmentPaymentUpdateDTO;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/appointments")
@Tag(name = "5 - Appointments")
@RequiredArgsConstructor
class AppointmentRestController {

    private final AppointmentService appointmentService;
    private final BlockedDayService blockedDayService;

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

    @GetMapping("/blocked-days")
    @Operation(summary = "Get blocked days within a date range")
    ResponseEntity<List<String>> getBlockedDays(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Long employeeId) {
        return ResponseEntity.ok(blockedDayService.getBlockedDaysInRange(from, to, employeeId));
    }

    @GetMapping("/blocked-days/details")
    @Operation(summary = "Get blocked days with employee detail within a date range")
    ResponseEntity<List<BlockedDayDetailDTO>> getBlockedDayDetails(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(blockedDayService.getBlockedDayDetailsInRange(from, to));
    }

    @GetMapping("/available-slots")
    @Operation(summary = "Get available time slots for a service on a given date")
    ResponseEntity<List<String>> getAvailableSlots(
            @RequestParam Long serviceId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long employeeId) {
        return ResponseEntity.ok(appointmentService.getAvailableSlots(serviceId, date, employeeId));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Cancel an appointment")
    ResponseEntity<java.util.Map<String, Object>> cancel(
            @PathVariable Long id, 
            @RequestParam(defaultValue = "false") boolean notifyClient) {
        
        boolean notified = appointmentService.cancelAppointment(id, notifyClient);
        return ResponseEntity.ok(java.util.Map.of("notified", notified));
    }

    @GetMapping("/block-day/preview")
    public ResponseEntity<BlockDayPreviewDTO> previewBlockDay(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long employeeId) {
        return ResponseEntity.ok(blockedDayService.previewBlockDay(date, employeeId));
    }

    @PostMapping("/block-day")
    @Operation(summary = "Block a day and optionally cancel existing appointments")
    ResponseEntity<BlockDayResultDTO> blockDay(
            @Valid @RequestBody BlockDayDTO dto,
            @RequestParam(defaultValue = "false") boolean cancelExisting) {
        return ResponseEntity.ok(blockedDayService.blockDay(dto, cancelExisting));
    }

    @DeleteMapping("/block-day")
    @Operation(summary = "Unblock a previously blocked day")
    ResponseEntity<Void> unblockDay(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long employeeId) {
        blockedDayService.unblockDay(date, employeeId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/block-time-range")
    @Operation(summary = "Block a time range within a day")
    ResponseEntity<BlockedTimeRangeDTO> blockTimeRange(@Valid @RequestBody BlockTimeRangeCreateDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(appointmentService.createBlockedTimeRange(dto));
    }

    @DeleteMapping("/block-time-range/{id}")
    @Operation(summary = "Delete a previously blocked time range")
    ResponseEntity<Void> deleteTimeRange(@PathVariable Long id) {
        appointmentService.deleteBlockedTimeRange(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/block-time-range")
    @Operation(summary = "List blocked time ranges within a date range")
    ResponseEntity<List<BlockedTimeRangeDTO>> getBlockedTimeRanges(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Long employeeId) {
        return ResponseEntity.ok(appointmentService.getBlockedTimeRangesInRange(from, to, employeeId));
    }

    @PatchMapping("/{id}/payment")
    public AppointmentDTO updatePayment(
            @PathVariable Long id,
            @RequestBody AppointmentPaymentUpdateDTO dto) {
        return appointmentService.updatePayment(id, dto);
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<AppointmentDTO> getById(@PathVariable Long id) {
        Appointment appointment = appointmentService.getById(id);
        return ResponseEntity.ok(AppointmentDTO.from(appointment));
    }

        @PostMapping("/{id}/confirm-transfer")
    @Operation(summary = "Provider confirms a pending bank transfer")
    public AppointmentDTO confirmTransfer(@PathVariable Long id) {
        return appointmentService.confirmTransfer(id);
    }

    @PostMapping("/{id}/reject-transfer")
    @Operation(summary = "Provider rejects a pending bank transfer (cancels appointment)")
    public AppointmentDTO rejectTransfer(@PathVariable Long id,
                                         @RequestBody(required = false) java.util.Map<String, String> body) {
        String reason = body == null ? null : body.get("reason");
        return appointmentService.rejectTransfer(id, reason);
    }

}

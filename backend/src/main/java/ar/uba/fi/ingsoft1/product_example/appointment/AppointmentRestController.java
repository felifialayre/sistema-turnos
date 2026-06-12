package ar.uba.fi.ingsoft1.product_example.appointment;

import java.time.LocalDate;
import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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
import org.springframework.web.multipart.MultipartFile;

import ar.uba.fi.ingsoft1.product_example.appointment.availability.SlotAvailabilityService;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.BlockCreateDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.BlockDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.BlockPreviewDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.BlockResultDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.BlockingService;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.AppointmentBookingService;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.AppointmentCancellationService;
import ar.uba.fi.ingsoft1.product_example.appointment.payment.AppointmentPaymentService;
import ar.uba.fi.ingsoft1.product_example.appointment.payment.AppointmentPaymentUpdateDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.payment.TransferReceiptService;
import ar.uba.fi.ingsoft1.product_example.appointment.query.AppointmentQueryService;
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

    private final AppointmentCancellationService appointmentCancellationService;
    private final AppointmentQueryService appointmentQueryService;
    private final AppointmentBookingService appointmentBookingService;
    private final AppointmentPaymentService appointmentPaymentService;
    private final BlockingService blockingService;
    private final SlotAvailabilityService slotAvailabilityService;
    private final TransferReceiptService transferReceiptService;

    @PostMapping(produces = "application/json")
    @Operation(summary = "Create a manual appointment for a walk-in client")
    ResponseEntity<AppointmentDTO> create(@Valid @NonNull @RequestBody AppointmentCreateDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(appointmentBookingService.createAppointment(dto));
    }

    @GetMapping(produces = "application/json")
    @Operation(summary = "Get appointments by date")
    ResponseEntity<List<AppointmentDTO>> getByDate(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(appointmentQueryService.getAppointmentsByDate(date));
    }

    @GetMapping("/range")
    @Operation(summary = "Get appointments within a date range")
    ResponseEntity<List<AppointmentDTO>> getByRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(appointmentQueryService.getAppointmentsByRange(from, to));
    }

    @GetMapping("/blocks")
    @Operation(summary = "List blocks (full-day and time ranges) within a date range")
    ResponseEntity<List<BlockDTO>> getBlocks(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Long employeeId) {
        return ResponseEntity.ok(blockingService.getBlocksInRange(from, to, employeeId));
    }

    @GetMapping("/blocks/preview")
    @Operation(summary = "Preview the impact of blocking a day before confirming")
    ResponseEntity<BlockPreviewDTO> previewBlock(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long employeeId) {
        return ResponseEntity.ok(blockingService.previewBlock(date, employeeId));
    }

    @PostMapping("/blocks")
    @Operation(summary = "Create a block (full-day when no time range is sent, optionally cancelling appointments)")
    ResponseEntity<BlockResultDTO> createBlock(
            @Valid @RequestBody BlockCreateDTO dto,
            @RequestParam(defaultValue = "false") boolean cancelExisting) {
        return ResponseEntity.ok(blockingService.createBlock(dto, cancelExisting));
    }

    @DeleteMapping("/blocks/{id}")
    @Operation(summary = "Delete a block by id")
    ResponseEntity<Void> deleteBlock(@PathVariable Long id) {
        blockingService.deleteBlock(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/available-slots")
    @Operation(summary = "Get available time slots for a service on a given date")
    ResponseEntity<List<String>> getAvailableSlots(
            @RequestParam Long serviceId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long employeeId) {
        return ResponseEntity.ok(slotAvailabilityService.getAvailableSlots(serviceId, date, employeeId));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Cancel an appointment")
    ResponseEntity<java.util.Map<String, Object>> cancel(
            @PathVariable Long id, 
            @RequestParam(defaultValue = "false") boolean notifyClient) {
        
        boolean notified = appointmentCancellationService.cancelAppointment(id, notifyClient);
        return ResponseEntity.ok(java.util.Map.of("notified", notified));
    }

    @PatchMapping("/{id}/payment")
    public AppointmentDTO updatePayment(
            @PathVariable Long id,
            @RequestBody AppointmentPaymentUpdateDTO dto) {
        return appointmentPaymentService.updatePayment(id, dto);
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<AppointmentDTO> getById(@PathVariable Long id) {
        Appointment appointment = appointmentQueryService.getById(id);
        return ResponseEntity.ok(AppointmentDTO.from(appointment));
    }

        @PostMapping("/{id}/confirm-transfer")
    @Operation(summary = "Provider confirms a pending bank transfer")
    public AppointmentDTO confirmTransfer(@PathVariable Long id) {
        return appointmentPaymentService.confirmTransfer(id);
    }

    @PostMapping("/{id}/reject-transfer")
    @Operation(summary = "Provider rejects a pending bank transfer (cancels appointment)")
    public AppointmentDTO rejectTransfer(@PathVariable Long id,
                                         @RequestBody(required = false) java.util.Map<String, String> body) {
        String reason = body == null ? null : body.get("reason");
        return appointmentPaymentService.rejectTransfer(id, reason);
    }

    @PostMapping(value = "/{id}/transfer-receipt", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Cliente sube el comprobante de transferencia")
    public ResponseEntity<Void> uploadTransferReceipt(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file) {
        transferReceiptService.uploadReceipt(id, file);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{id}/transfer-receipt")
    @Operation(summary = "Prestador descarga el comprobante de transferencia")
    public ResponseEntity<Resource> downloadTransferReceipt(@PathVariable Long id) {
        Resource resource = transferReceiptService.downloadReceipt(id);
        String contentType = "application/octet-stream";
        try {
            String filename = resource.getFilename();
            if (filename != null) {
                if (filename.endsWith(".pdf")) contentType = "application/pdf";
                else if (filename.endsWith(".jpg") || filename.endsWith(".jpeg")) contentType = "image/jpeg";
                else if (filename.endsWith(".png")) contentType = "image/png";
                else if (filename.endsWith(".webp")) contentType = "image/webp";
            }
        } catch (Exception ignored) {}

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"comprobante_turno_" + id + "\"")
                .body(resource);
    }

}

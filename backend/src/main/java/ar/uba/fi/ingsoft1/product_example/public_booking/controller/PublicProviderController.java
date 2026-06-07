package ar.uba.fi.ingsoft1.product_example.public_booking.controller;

import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentCreateDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.SlotHoldCreateDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.SlotHoldDTO;
import ar.uba.fi.ingsoft1.product_example.public_booking.dto.PublicEmployeeDTO;
import ar.uba.fi.ingsoft1.product_example.public_booking.dto.PublicProviderDTO;
import ar.uba.fi.ingsoft1.product_example.public_booking.service.PublicBookingService;
import ar.uba.fi.ingsoft1.product_example.public_booking.service.PublicEmployeeService;
import ar.uba.fi.ingsoft1.product_example.public_booking.service.PublicProviderService;
import ar.uba.fi.ingsoft1.product_example.shared.PageResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/public/providers")
@RequiredArgsConstructor
@Tag(name = "Public provider")
public class PublicProviderController {

    private final PublicProviderService publicProviderService;
    private final PublicEmployeeService publicEmployeeService;
    private final PublicBookingService publicBookingService;

    @GetMapping("/{slug}/services/{serviceId}/active-days")
    public List<Integer> getActiveDays(
            @PathVariable String slug,
            @PathVariable Long serviceId
    ) {
        return publicProviderService.getActiveDays(slug, serviceId);
    }

    @GetMapping("/{slug}")
    public PublicProviderDTO getProvider(@PathVariable String slug) {
        return publicProviderService.getProviderDetails(slug);
    }

    @GetMapping("/{slug}/employees")
    public PageResponse<PublicEmployeeDTO> getEmployeesForService(
            @PathVariable String slug,
            @RequestParam Long serviceId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sort
    ) {
        return publicEmployeeService.getEmployeesForService(slug, serviceId, page, size);
    }

    @GetMapping("/{slug}/available-slots")
    public List<String> getAvailableSlots(
            @PathVariable String slug,
            @RequestParam Long serviceId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) String holdToken
    ) {
        return publicBookingService.getAvailableSlots(slug, serviceId, date, employeeId, holdToken);
    }

    @PostMapping("/{slug}/appointments")
    @ResponseStatus(HttpStatus.CREATED)
    public AppointmentDTO createAppointment(
            @PathVariable String slug,
            @Valid @RequestBody AppointmentCreateDTO data,
            @RequestParam(required = false) String holdToken
    ) {
        return publicBookingService.createAppointment(slug, data, holdToken);
    }

    @PostMapping("/{slug}/slot-holds")
    @ResponseStatus(HttpStatus.CREATED)
    public SlotHoldDTO createSlotHold(
            @PathVariable String slug,
            @Valid @RequestBody SlotHoldCreateDTO data
    ) {
        return publicBookingService.createSlotHold(slug, data);
    }

    @GetMapping("/{slug}/slot-holds/{token}")
    public SlotHoldDTO getSlotHold(@PathVariable String slug, @PathVariable String token) {
        return publicBookingService.getSlotHold(token);
    }

    @DeleteMapping("/{slug}/slot-holds/{token}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void releaseSlotHold(@PathVariable String slug, @PathVariable String token) {
        publicBookingService.releaseSlotHold(token);
    }
}
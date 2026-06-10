package ar.uba.fi.ingsoft1.product_example.public_booking.service;

import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentCreateDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.availability.SlotAvailabilityService;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.AppointmentBookingService;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.SlotHoldCreateDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.SlotHoldDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.SlotHoldService;
import ar.uba.fi.ingsoft1.product_example.public_booking.util.PublicBookingSecurityHelper;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PublicBookingService {

    private final ProviderLookupService providerLookupService;
    private final AppointmentBookingService appointmentBookingService;
    private final SlotAvailabilityService slotAvailabilityService;
    private final SlotHoldService slotHoldService;
    private final PublicBookingSecurityHelper securityUtil;

    @Transactional(readOnly = true)
    public List<String> getAvailableSlots(String slug, Long serviceId, LocalDate date, Long employeeId, String holdToken) {
        User provider = providerLookupService.findBySlug(slug);
        return slotAvailabilityService.getAvailableSlotsForProvider(provider, serviceId, date, employeeId, holdToken);
    }

    @Transactional
    public AppointmentDTO createAppointment(String slug, AppointmentCreateDTO data, String holdToken) {
        String token = holdToken != null ? holdToken : data.holdToken();
        AppointmentCreateDTO effectiveData = overrideEmailIfClientLoggedIn(data);
        User provider = providerLookupService.findBySlug(slug);
        return appointmentBookingService.createPublicAppointment(provider, effectiveData, token);
    }

    @Transactional
    public SlotHoldDTO createSlotHold(String slug, SlotHoldCreateDTO data) {
        User provider = providerLookupService.findBySlug(slug);
        return slotHoldService.createHold(provider, data);
    }

    @Transactional(readOnly = true)
    public SlotHoldDTO getSlotHold(String token) {
        return slotHoldService.getActiveHold(token);
    }

    @Transactional
    public void releaseSlotHold(String token) {
        slotHoldService.releaseHold(token);
    }

    private AppointmentCreateDTO overrideEmailIfClientLoggedIn(AppointmentCreateDTO data) {
        String email = securityUtil.getAuthenticatedUserEmailIfClient();
        if (email == null) {
            return data;
        }
        return new AppointmentCreateDTO(
                data.catalogServiceId(),
                data.employeeId(),
                data.date(),
                data.startTime(),
                data.clientName(),
                data.clientLastName(),
                email,
                data.clientPhone(),
                data.internalNote(),
                data.telegramChatId(),
                data.paymentStatus(),
                data.amountPaid(),
                data.paymentMethod(),
                data.holdToken()
        );
    }
}
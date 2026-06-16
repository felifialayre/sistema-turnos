package ar.uba.fi.ingsoft1.product_example.public_booking.service;

import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentCreateDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.AppointmentBookingService;
import ar.uba.fi.ingsoft1.product_example.appointment.availability.SlotAvailabilityService;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.SlotHoldService;
import ar.uba.fi.ingsoft1.product_example.public_booking.util.PublicBookingSecurityHelper;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PublicBookingServiceTest {

    @Mock private ProviderLookupService providerLookupService;
    @Mock private AppointmentBookingService appointmentBookingService;
    @Mock private SlotAvailabilityService slotAvailabilityService;
    @Mock private SlotHoldService slotHoldService;
    @Mock private PublicBookingSecurityHelper securityUtil;


    @InjectMocks
    private PublicBookingService publicBookingService;

    private User provider;
    private AppointmentCreateDTO inputDto;

    @BeforeEach
    void setUp() {
        provider = new User();
        provider.setId(1L);

        inputDto = new AppointmentCreateDTO(10L, null, LocalDate.now(), LocalTime.of(10, 0),
                "Cliente", "Test", "guest@test.com", "111", null, null, null, null, null, "TOKEN");
    }

    @Test
    void createAppointment_OverwritesEmailIfUserIsLoggedIn() {
        when(providerLookupService.findBySlug("juan")).thenReturn(provider);
        when(securityUtil.getAuthenticatedUserEmailIfClient()).thenReturn("logged@test.com");
        
        AppointmentDTO expectedResponse = new AppointmentDTO(1L, 10L, "Corte", null, null,
                LocalDate.now(), LocalTime.of(10, 0), LocalTime.of(10, 30),
                "Cliente", "Test", "logged@test.com", "111", null, false, false, null, null, false, null, false,
                null, null, null, null, null, null, null);
                
        when(appointmentBookingService.createPublicAppointment(eq(provider), any(AppointmentCreateDTO.class), eq("TOKEN")))
                .thenReturn(expectedResponse);

        AppointmentDTO result = publicBookingService.createAppointment("juan", inputDto, "TOKEN");

        assertEquals("logged@test.com", result.clientEmail());
        
        verify(appointmentBookingService).createPublicAppointment(
                eq(provider),
                org.mockito.ArgumentMatchers.argThat(dto -> dto.clientEmail().equals("logged@test.com")),
                eq("TOKEN")
        );
    }

    @Test
    void createAppointment_keepsOriginalEmailWhenNotLoggedIn_andFallsBackToDtoToken() {
        when(securityUtil.getAuthenticatedUserEmailIfClient()).thenReturn(null);
        when(providerLookupService.findBySlug("juan")).thenReturn(provider);

        // If holdToken is null in the parameter, you must use the one from the DTO ("TOKEN"), and the DTO is not modified.
        publicBookingService.createAppointment("juan", inputDto, null);

        verify(appointmentBookingService).createPublicAppointment(eq(provider), eq(inputDto), eq("TOKEN"));
    }

    @Test
    void getAvailableSlots_delegatesToSlotAvailabilityService() {
        LocalDate date = LocalDate.now().plusDays(1);
        when(providerLookupService.findBySlug("juan")).thenReturn(provider);
        when(slotAvailabilityService.getAvailableSlotsForProvider(provider, 10L, date, 5L, "tok"))
                .thenReturn(List.of("09:00", "09:30"));

        List<String> slots = publicBookingService.getAvailableSlots("juan", 10L, date, 5L, "tok");

        assertEquals(List.of("09:00", "09:30"), slots);
    }

    @Test
    void createSlotHold_delegatesToSlotHoldService() {
        when(providerLookupService.findBySlug("juan")).thenReturn(provider);

        publicBookingService.createSlotHold("juan", null);

        verify(slotHoldService).createHold(provider, null);
    }

    @Test
    void getSlotHold_delegatesToSlotHoldService() {
        publicBookingService.getSlotHold("tok");
        verify(slotHoldService).getActiveHold("tok");
    }

    @Test
    void releaseSlotHold_delegatesToSlotHoldService() {
        publicBookingService.releaseSlotHold("tok");
        verify(slotHoldService).releaseHold("tok");
    }
}
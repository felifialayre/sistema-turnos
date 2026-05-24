package ar.uba.fi.ingsoft1.product_example.appointment;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AppointmentBlockDayTest {

    private static final ZoneId ZONE = ZoneId.of("America/Argentina/Buenos_Aires");

    @Mock
    private AppointmentRepository appointmentRepository;

    @Mock
    private UserRepository userRepository;


    @Mock
    private BlockedDayRepository blockedDayRepository;

    @Mock
    private BlockedTimeRangeRepository blockedTimeRangeRepository;

    @Mock
    private SlotHoldRepository slotHoldRepository;

    @InjectMocks
    private AppointmentService appointmentService;

    @Captor
    private ArgumentCaptor<Appointment> appointmentCaptor;

    private User mockProvider;
    private LocalDate futureDate;

    @BeforeEach
    void setUp() {
        mockProvider = new User();
        mockProvider.setId(1L);
        mockProvider.setUsername("prestador@test.com");

        JwtUserDetails jwtUser = new JwtUserDetails("prestador@test.com", UserRole.ADMIN, "Peluquería", "Prestador de prueba");
        Authentication authentication = mock(Authentication.class);
        lenient().when(authentication.getPrincipal()).thenReturn(jwtUser);
        SecurityContext securityContext = mock(SecurityContext.class);
        lenient().when(securityContext.getAuthentication()).thenReturn(authentication);
        SecurityContextHolder.setContext(securityContext);

        lenient().when(userRepository.findByUsername("prestador@test.com")).thenReturn(Optional.of(mockProvider));

        futureDate = ZonedDateTime.now(ZONE).toLocalDate().plusDays(5);
    }

    @Test
    void previewBlockDayShouldIdentifyAffectedFutureAppointments() {
        Appointment appt1 = new Appointment();
        appt1.setId(10L);
        appt1.setClientName("Alice");
        appt1.setDate(futureDate);
        appt1.setStartTime(LocalTime.of(10, 0));
        appt1.setCancelled(false);

        Appointment appt2 = new Appointment();
        appt2.setId(11L);
        appt2.setClientName("Bob");
        appt2.setDate(futureDate);
        appt2.setStartTime(LocalTime.of(11, 0));
        appt2.setCancelled(false);

        Appointment cancelledAppt = new Appointment();
        cancelledAppt.setId(12L);
        cancelledAppt.setClientName("Charlie");
        cancelledAppt.setDate(futureDate);
        cancelledAppt.setStartTime(LocalTime.of(12, 0));
        cancelledAppt.setCancelled(true);

        when(appointmentRepository.findByProviderAndDate(mockProvider, futureDate))
                .thenReturn(List.of(appt1, appt2, cancelledAppt));

        BlockDayPreviewDTO preview = appointmentService.previewBlockDay(futureDate, null);

        assertNotNull(preview);
        assertEquals(2, preview.affectedAppointments());
        assertTrue(preview.clientNames().contains("Alice"));
        assertTrue(preview.clientNames().contains("Bob"));
        assertFalse(preview.clientNames().contains("Charlie"));
    }

    @Test
    void blockDayShouldCancelAppointmentsWithDefaultProviderReason() {
        Appointment appt1 = new Appointment();
        appt1.setId(10L);
        appt1.setDate(futureDate);
        appt1.setCancelled(false);

        when(appointmentRepository.findByProviderAndDate(mockProvider, futureDate))
                .thenReturn(List.of(appt1));

        BlockDayDTO blockDto = new BlockDayDTO(futureDate, null, null); 

        appointmentService.blockDay(blockDto, true);

        verify(appointmentRepository).save(appointmentCaptor.capture());
        Appointment cancelled = appointmentCaptor.getValue();

        assertTrue(cancelled.getCancelled());
        assertEquals("Day blocked.", cancelled.getCancellationReason());
        assertNotNull(cancelled.getCancelledAt());
    }

    @Test
    void blockDayShouldCancelAppointmentsWithCustomReason() {
        Appointment appt1 = new Appointment();
        appt1.setId(10L);
        appt1.setDate(futureDate);
        appt1.setCancelled(false);

        when(appointmentRepository.findByProviderAndDate(mockProvider, futureDate))
                .thenReturn(List.of(appt1));

        BlockDayDTO blockDto = new BlockDayDTO(futureDate, "Power outage", null);

        appointmentService.blockDay(blockDto, true);

        verify(appointmentRepository).save(appointmentCaptor.capture());
        Appointment cancelled = appointmentCaptor.getValue();

        assertTrue(cancelled.getCancelled());
        assertEquals("Power outage", cancelled.getCancellationReason());
    }

    @Test
    void blockDayShouldFailIfDateIsNotInTheFuture() {
        LocalDate pastDate = ZonedDateTime.now(ZONE).toLocalDate().minusDays(1);
        BlockDayDTO blockDto = new BlockDayDTO(pastDate, null, null);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> {
            appointmentService.blockDay(blockDto, true);
        });

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertTrue(exception.getReason().contains("past dates"));
        
        verify(appointmentRepository, never()).findAllIncludingCancelledByProviderAndDate(any(), any());
        verify(appointmentRepository, never()).save(any());
    }
}

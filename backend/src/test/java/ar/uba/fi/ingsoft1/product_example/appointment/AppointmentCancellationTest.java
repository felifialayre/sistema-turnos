package ar.uba.fi.ingsoft1.product_example.appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.availability.LocalScheduleService;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.SlotHoldRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.AppointmentCancellationService;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.ClientCancellationCounterService;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.RefundCalculator;
import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;
import ar.uba.fi.ingsoft1.product_example.telegram.notification.TelegramNotificationService;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.repository.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;

@ExtendWith(MockitoExtension.class)
public class AppointmentCancellationTest {

    @Mock
    private AppointmentRepository appointmentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SlotHoldRepository slotHoldRepository;

    @Mock
    private TelegramNotificationService telegramNotificationService;


    @Mock
    private ClientCancellationCounterService cancellationCounterService;

    @Mock
    private CurrentUserResolver currentUserResolver;

    @org.mockito.Spy private LocalScheduleService localScheduleService = new LocalScheduleService();
    @org.mockito.Spy private RefundCalculator refundCalculator = new RefundCalculator();

    @InjectMocks
    private AppointmentCancellationService appointmentService;

    @Captor
    private ArgumentCaptor<Appointment> appointmentCaptor;

    private User mockProvider;
    private User mockOtherProvider;

    @BeforeEach
    void setUp() {
        mockProvider = new User();
        mockProvider.setId(1L);
        mockProvider.setUsername("prestador@test.com");

        mockOtherProvider = new User();
        mockOtherProvider.setId(2L);
        mockOtherProvider.setUsername("otro@test.com");

        JwtUserDetails jwtUser = new JwtUserDetails("prestador@test.com", UserRole.ADMIN, "Peluquería", "Prestador de prueba");
        Authentication authentication = mock(Authentication.class);
        lenient().when(authentication.getPrincipal()).thenReturn(jwtUser);
        SecurityContext securityContext = mock(SecurityContext.class);
        lenient().when(securityContext.getAuthentication()).thenReturn(authentication);
        SecurityContextHolder.setContext(securityContext);

        lenient().when(userRepository.findByUsername("prestador@test.com")).thenReturn(Optional.of(mockProvider));
        lenient().when(currentUserResolver.getCurrentUser()).thenReturn(mockProvider);
    }

    @Test
    void cancelFutureAppointmentSuccessfully() {
        Appointment futureAppointment = new Appointment();
        futureAppointment.setId(10L);
        futureAppointment.setProvider(mockProvider);
        futureAppointment.setDate(LocalDate.now().plusDays(2));
        futureAppointment.setStartTime(LocalTime.of(15, 0));
        futureAppointment.setCancelled(false);

        when(appointmentRepository.findById(10L)).thenReturn(Optional.of(futureAppointment));

        appointmentService.cancelAppointment(10L, false);

        verify(appointmentRepository).save(appointmentCaptor.capture());
        Appointment savedAppointment = appointmentCaptor.getValue();

        assertTrue(savedAppointment.getCancelled());
        assertEquals("cancelación del prestador", savedAppointment.getCancellationReason());
        assertNotNull(savedAppointment.getCancelledAt());
    }

    @Test
    void cancelPastAppointmentThrowsException() {
        Appointment pastAppointment = new Appointment();
        pastAppointment.setId(20L);
        pastAppointment.setProvider(mockProvider);
        pastAppointment.setDate(LocalDate.now().minusDays(1)); // Yesterday date
        pastAppointment.setStartTime(LocalTime.of(10, 0));
        pastAppointment.setCancelled(false);

        when(appointmentRepository.findById(20L)).thenReturn(Optional.of(pastAppointment));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> {
            appointmentService.cancelAppointment(20L, false);
        });

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertTrue(exception.getReason().contains("Cannot cancel a past appointment"));
        
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void cancelAlreadyCancelledAppointmentThrowsException() {
        Appointment cancelledAppointment = new Appointment();
        cancelledAppointment.setId(30L);
        cancelledAppointment.setProvider(mockProvider);
        cancelledAppointment.setDate(LocalDate.now().plusDays(2));
        cancelledAppointment.setStartTime(LocalTime.of(10, 0));
        cancelledAppointment.setCancelled(true);

        when(appointmentRepository.findById(30L)).thenReturn(Optional.of(cancelledAppointment));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> {
            appointmentService.cancelAppointment(30L, false);
        });

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertTrue(exception.getReason().contains("already cancelled"));
        
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void cancelOtherProviderAppointmentThrowsException() {
        Appointment otherProviderAppointment = new Appointment();
        otherProviderAppointment.setId(40L);
        otherProviderAppointment.setProvider(mockOtherProvider);
        otherProviderAppointment.setDate(LocalDate.now().plusDays(2));
        otherProviderAppointment.setStartTime(LocalTime.of(10, 0));
        otherProviderAppointment.setCancelled(false);

        when(appointmentRepository.findById(40L)).thenReturn(Optional.of(otherProviderAppointment));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> {
            appointmentService.cancelAppointment(40L, false);
        });

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        assertTrue(exception.getReason().contains("only cancel your own"));
        
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void cancelAndNotifyClientSuccessfully() {
        Appointment appointment = new Appointment();
        appointment.setId(50L);
        appointment.setProvider(mockProvider);
        appointment.setDate(LocalDate.now().plusDays(1));
        appointment.setStartTime(LocalTime.of(10, 0));
        appointment.setCancelled(false);

        appointment.setClientTelegramChatId(123456789L); 

        when(appointmentRepository.findById(50L)).thenReturn(Optional.of(appointment));
        when(telegramNotificationService.sendCancellationNotice(eq(123456789L), eq(appointment), any())).thenReturn(true);

        boolean notified = appointmentService.cancelAppointment(50L, true);

        // We verified that it was canceled, the message was sent, and the method returned true
        assertTrue(notified);
        verify(telegramNotificationService).sendCancellationNotice(eq(123456789L), eq(appointment), any());
        verify(appointmentRepository).save(any(Appointment.class));
    }

    @Test
    void cancelAndNotifyFailsButCancellationSucceeds() {
        Appointment appointment = new Appointment();
        appointment.setId(60L);
        appointment.setProvider(mockProvider);
        appointment.setDate(LocalDate.now().plusDays(1));
        appointment.setStartTime(LocalTime.of(10, 0));
        appointment.setCancelled(false);
        appointment.setClientTelegramChatId(123456789L);

        when(appointmentRepository.findById(60L)).thenReturn(Optional.of(appointment));
        
        // We simulate that Telegram goes down or gives an error when sending the message
        doThrow(new RuntimeException("Telegram API Error"))
            .when(telegramNotificationService).sendCancellationNotice(anyLong(), any(), any());

        // We execute by passing true to the checkbox
        boolean notified = appointmentService.cancelAppointment(60L, true);

        // It must return false (not notified), BUT the save must have been executed anyway
        assertFalse(notified);
        verify(appointmentRepository).save(any(Appointment.class));
    }


}
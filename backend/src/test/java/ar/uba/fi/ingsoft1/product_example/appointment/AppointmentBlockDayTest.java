package ar.uba.fi.ingsoft1.product_example.appointment;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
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
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.telegram.TelegramBotService;
import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.UserRole;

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

    @Mock
    private TelegramBotService telegramBotService;

    @Mock
    private ClientCancellationCounterService cancellationCounterService;

    @Mock
    private CurrentUserResolver currentUserResolver;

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
        lenient().when(currentUserResolver.get()).thenReturn(mockProvider);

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

    @Test
    void blockDayShouldNotifyClientsWithTelegramAndCountResults() {
        Appointment withTelegram = new Appointment();
        withTelegram.setId(10L);
        withTelegram.setDate(futureDate);
        withTelegram.setCancelled(false);
        withTelegram.setClientTelegramChatId(111L);

        Appointment telegramFails = new Appointment();
        telegramFails.setId(11L);
        telegramFails.setDate(futureDate);
        telegramFails.setCancelled(false);
        telegramFails.setClientTelegramChatId(222L);

        Appointment withoutTelegram = new Appointment();
        withoutTelegram.setId(12L);
        withoutTelegram.setDate(futureDate);
        withoutTelegram.setCancelled(false);

        when(appointmentRepository.findByProviderAndDate(mockProvider, futureDate))
                .thenReturn(List.of(withTelegram, telegramFails, withoutTelegram));
        when(telegramBotService.sendCancellationNotice(eq(111L), any(), any())).thenReturn(true);
        when(telegramBotService.sendCancellationNotice(eq(222L), any(), any())).thenReturn(false);

        BlockDayDTO blockDto = new BlockDayDTO(futureDate, null, null);

        BlockDayResultDTO result = appointmentService.blockDay(blockDto, true);

        assertEquals(3, result.cancelled());
        assertEquals(1, result.notified());
        assertEquals(2, result.failed());
        verify(appointmentRepository, times(3)).save(any());
        verify(telegramBotService, never()).sendCancellationNotice(eq(0L), any(), any());
    }

    @Test
    void blockDayShouldKeepCancellingEvenIfNotificationThrows() {
        Appointment appt = new Appointment();
        appt.setId(10L);
        appt.setDate(futureDate);
        appt.setCancelled(false);
        appt.setClientTelegramChatId(111L);

        when(appointmentRepository.findByProviderAndDate(mockProvider, futureDate))
                .thenReturn(List.of(appt));
        when(telegramBotService.sendCancellationNotice(eq(111L), any(), any()))
                .thenThrow(new RuntimeException("telegram down"));

        BlockDayDTO blockDto = new BlockDayDTO(futureDate, null, null);

        BlockDayResultDTO result = appointmentService.blockDay(blockDto, true);

        assertEquals(1, result.cancelled());
        assertEquals(0, result.notified());
        assertEquals(1, result.failed());
        verify(appointmentRepository).save(appointmentCaptor.capture());
        assertTrue(appointmentCaptor.getValue().getCancelled());
        verify(blockedDayRepository).save(any());
    }

    @Test
    void blockDayWithoutCancelExistingDoesNotNotify() {
        BlockDayDTO blockDto = new BlockDayDTO(futureDate, null, null);

        BlockDayResultDTO result = appointmentService.blockDay(blockDto, false);

        assertEquals(0, result.cancelled());
        assertEquals(0, result.notified());
        assertEquals(0, result.failed());
        verify(appointmentRepository, never()).save(any());
        verify(telegramBotService, never()).sendCancellationNotice(any(), any(), any());
    }
}
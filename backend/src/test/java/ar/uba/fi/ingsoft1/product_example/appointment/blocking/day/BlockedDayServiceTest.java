package ar.uba.fi.ingsoft1.product_example.appointment.blocking.day;
import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.timerange.BlockedTimeRangeRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.ClientCancellationCounterService;
import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;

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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.telegram.notification.TelegramNotificationService;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;

@ExtendWith(MockitoExtension.class)
class BlockedDayServiceTest {

    private static final ZoneId ZONE = ZoneId.of("America/Argentina/Buenos_Aires");

    @Mock private AppointmentRepository appointmentRepository;
    @Mock private BlockedDayRepository blockedDayRepository;
    @Mock private BlockedTimeRangeRepository blockedTimeRangeRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private TelegramNotificationService telegramNotificationService;
    @Mock private ClientCancellationCounterService cancellationCounterService;
    @Mock private CurrentUserResolver currentUserResolver;

    @InjectMocks
    private BlockedDayService blockedDayService;

    @Captor
    private ArgumentCaptor<Appointment> appointmentCaptor;

    private User provider;
    private LocalDate futureDate;

    @BeforeEach
    void setUp() {
        provider = new User();
        provider.setId(1L);
        provider.setUsername("prestador@test.com");

        lenient().when(currentUserResolver.get()).thenReturn(provider);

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

        when(appointmentRepository.findByProviderAndDate(provider, futureDate))
                .thenReturn(List.of(appt1, appt2, cancelledAppt));

        BlockDayPreviewDTO preview = blockedDayService.previewBlockDay(futureDate, null);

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

        when(appointmentRepository.findByProviderAndDate(provider, futureDate))
                .thenReturn(List.of(appt1));

        BlockDayDTO blockDto = new BlockDayDTO(futureDate, null, null);

        blockedDayService.blockDay(blockDto, true);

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

        when(appointmentRepository.findByProviderAndDate(provider, futureDate))
                .thenReturn(List.of(appt1));

        BlockDayDTO blockDto = new BlockDayDTO(futureDate, "Power outage", null);

        blockedDayService.blockDay(blockDto, true);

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
            blockedDayService.blockDay(blockDto, true);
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

        when(appointmentRepository.findByProviderAndDate(provider, futureDate))
                .thenReturn(List.of(withTelegram, telegramFails, withoutTelegram));
        when(telegramNotificationService.sendCancellationNotice(eq(111L), any(), any())).thenReturn(true);
        when(telegramNotificationService.sendCancellationNotice(eq(222L), any(), any())).thenReturn(false);

        BlockDayDTO blockDto = new BlockDayDTO(futureDate, null, null);

        BlockDayResultDTO result = blockedDayService.blockDay(blockDto, true);

        assertEquals(3, result.cancelled());
        assertEquals(1, result.notified());
        assertEquals(2, result.failed());
        verify(appointmentRepository, times(3)).save(any());
        verify(telegramNotificationService, never()).sendCancellationNotice(eq(0L), any(), any());
    }

    @Test
    void blockDayShouldKeepCancellingEvenIfNotificationThrows() {
        Appointment appt = new Appointment();
        appt.setId(10L);
        appt.setDate(futureDate);
        appt.setCancelled(false);
        appt.setClientTelegramChatId(111L);

        when(appointmentRepository.findByProviderAndDate(provider, futureDate))
                .thenReturn(List.of(appt));
        when(telegramNotificationService.sendCancellationNotice(eq(111L), any(), any()))
                .thenThrow(new RuntimeException("telegram down"));

        BlockDayDTO blockDto = new BlockDayDTO(futureDate, null, null);

        BlockDayResultDTO result = blockedDayService.blockDay(blockDto, true);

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

        BlockDayResultDTO result = blockedDayService.blockDay(blockDto, false);

        assertEquals(0, result.cancelled());
        assertEquals(0, result.notified());
        assertEquals(0, result.failed());
        verify(appointmentRepository, never()).save(any());
        verify(telegramNotificationService, never()).sendCancellationNotice(any(), any(), any());
    }

    // === Tests movidos desde AppointmentServiceProviderTest ===

    @Test
    void getBlockedDaysInRange_emptyRepoReturnsEmptyList() {
        when(blockedDayRepository.findByProviderAndDateBetween(eq(provider), any(), any()))
                .thenReturn(List.of());

        List<String> result = blockedDayService.getBlockedDaysInRange(
                LocalDate.now(), LocalDate.now().plusDays(7), null);
        assertTrue(result.isEmpty());
    }

    @Test
    void getBlockedDaysInRange_returnsGlobalBlocksWhenEmployeeIdIsNull() {
        BlockedDay b = new BlockedDay(provider, LocalDate.of(2026, 5, 25), "x", null);
        when(blockedDayRepository.findByProviderAndDateBetween(eq(provider), any(), any()))
                .thenReturn(List.of(b));

        List<String> result = blockedDayService.getBlockedDaysInRange(
                LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 31), null);
        assertEquals(List.of("2026-05-25"), result);
    }

    @Test
    void getBlockedDaysInRange_filtersByEmployeeId() {
        Employee emp = new Employee(); emp.setId(7L); emp.setUser(provider);
        BlockedDay global = new BlockedDay(provider, LocalDate.of(2026, 5, 10), null, null);
        BlockedDay forEmp = new BlockedDay(provider, LocalDate.of(2026, 5, 20), null, emp);
        Employee other = new Employee(); other.setId(8L); other.setUser(provider);
        BlockedDay otherEmp = new BlockedDay(provider, LocalDate.of(2026, 5, 25), null, other);

        when(blockedDayRepository.findByProviderAndDateBetween(eq(provider), any(), any()))
                .thenReturn(List.of(global, forEmp, otherEmp));

        List<String> result = blockedDayService.getBlockedDaysInRange(
                LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 31), 7L);
        assertTrue(result.contains("2026-05-10"));
        assertTrue(result.contains("2026-05-20"));
        assertFalse(result.contains("2026-05-25"));
    }

    @Test
    void getBlockedDayDetailsInRange_returnsDtoWithEmployeeName() {
        Employee emp = new Employee(); emp.setId(7L); emp.setName("Ana"); emp.setUser(provider);
        BlockedDay b = new BlockedDay(provider, LocalDate.of(2026, 5, 25), "vacaciones", emp);

        when(blockedDayRepository.findByProviderAndDateBetween(eq(provider), any(), any()))
                .thenReturn(List.of(b));

        List<BlockedDayDetailDTO> result = blockedDayService.getBlockedDayDetailsInRange(
                LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 31));
        assertEquals(1, result.size());
        assertEquals("Ana", result.get(0).employeeName());
        assertEquals(7L, result.get(0).employeeId());
    }

    @Test
    void unblockDay_existingBlockedDayIsDeleted() {
        BlockedDay b = new BlockedDay(provider, LocalDate.of(2026, 5, 25), null, null);
        when(blockedDayRepository.findByProviderAndDateAndEmployeeIsNull(provider, LocalDate.of(2026, 5, 25)))
                .thenReturn(Optional.of(b));

        blockedDayService.unblockDay(LocalDate.of(2026, 5, 25), null);

        verify(blockedDayRepository).delete(b);
    }

    @Test
    void unblockDay_nonExistentBlockedDayReturns404() {
        when(blockedDayRepository.findByProviderAndDateAndEmployeeIsNull(eq(provider), any()))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> blockedDayService.unblockDay(LocalDate.of(2026, 5, 25), null));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void blockDay_withoutCancelExisting_doesNotSaveExistingAppointmentsAsCancelled() {
        LocalDate date = LocalDate.now().plusDays(2);
        Appointment activo = new Appointment();
        activo.setId(1L); activo.setProvider(provider); activo.setDate(date); activo.setCancelled(false);

        lenient().when(appointmentRepository.findByProviderAndDate(provider, date)).thenReturn(List.of(activo));
        lenient().when(blockedTimeRangeRepository.findByProviderAndDate(provider, date)).thenReturn(List.of());
        when(blockedDayRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        blockedDayService.blockDay(new BlockDayDTO(date, "x", null), false);

        verify(appointmentRepository, never()).save(any(Appointment.class));
        verify(blockedDayRepository).save(any(BlockedDay.class));
    }

    @Test
    void previewBlockDay_withEmployeeIdFiltersByThatEmployee() {
        LocalDate date = LocalDate.now().plusDays(1);
        Employee emp1 = new Employee(); emp1.setId(7L); emp1.setUser(provider);
        Employee emp2 = new Employee(); emp2.setId(8L); emp2.setUser(provider);

        Appointment a1 = new Appointment();
        a1.setEmployee(emp1); a1.setClientName("Ana"); a1.setCancelled(false); a1.setDate(date);
        Appointment a2 = new Appointment();
        a2.setEmployee(emp2); a2.setClientName("Bob"); a2.setCancelled(false); a2.setDate(date);

        when(appointmentRepository.findByProviderAndDate(provider, date)).thenReturn(List.of(a1, a2));
        when(employeeRepository.findById(7L)).thenReturn(Optional.of(emp1));
        when(blockedDayRepository.findByProviderAndDateAndEmployee(provider, date, emp1))
                .thenReturn(Optional.empty());

        BlockDayPreviewDTO preview = blockedDayService.previewBlockDay(date, 7L);

        assertEquals(Integer.valueOf(1), preview.affectedAppointments());
        assertEquals(List.of("Ana"), preview.clientNames());
    }
}

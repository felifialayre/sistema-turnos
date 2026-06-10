package ar.uba.fi.ingsoft1.product_example.appointment.blocking;

import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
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
class BlockingServiceTest {

    private static final ZoneId ZONE = ZoneId.of("America/Argentina/Buenos_Aires");

    @Mock private BlockRepository blockRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private AppointmentRepository appointmentRepository;
    @Mock private ClientCancellationCounterService cancellationCounterService;
    @Mock private TelegramNotificationService telegramNotificationService;
    @Mock private CurrentUserResolver currentUserResolver;

    @InjectMocks
    private BlockingService blockingService;

    @Captor
    private ArgumentCaptor<Appointment> appointmentCaptor;

    private User provider;
    private LocalDate futureDate;

    @BeforeEach
    void setUp() {
        provider = new User();
        provider.setId(1L);
        provider.setUsername("prestador@test.com");

        lenient().when(currentUserResolver.getCurrentUser()).thenReturn(provider);

        futureDate = ZonedDateTime.now(ZONE).toLocalDate().plusDays(5);
    }

    @Test
    void previewBlockShouldIdentifyAffectedFutureAppointments() {
        Appointment appt1 = appointment("Alice", LocalTime.of(10, 0), false);
        Appointment appt2 = appointment("Bob", LocalTime.of(11, 0), false);
        Appointment cancelledAppt = appointment("Charlie", LocalTime.of(12, 0), true);

        when(appointmentRepository.findByProviderAndDate(provider, futureDate))
                .thenReturn(List.of(appt1, appt2, cancelledAppt));

        BlockPreviewDTO preview = blockingService.previewBlock(futureDate, null);

        assertNotNull(preview);
        assertEquals(2, preview.affectedAppointments());
        assertTrue(preview.clientNames().contains("Alice"));
        assertTrue(preview.clientNames().contains("Bob"));
        assertFalse(preview.clientNames().contains("Charlie"));
    }

    @Test
    void previewBlockWithEmployeeIdFiltersByThatEmployee() {
        LocalDate date = LocalDate.now().plusDays(1);
        Employee emp1 = employee(7L);
        Employee emp2 = employee(8L);

        Appointment a1 = appointment("Ana", LocalTime.of(9, 0), false);
        a1.setEmployee(emp1);
        a1.setDate(date);
        Appointment a2 = appointment("Bob", LocalTime.of(9, 0), false);
        a2.setEmployee(emp2);
        a2.setDate(date);

        when(appointmentRepository.findByProviderAndDate(provider, date)).thenReturn(List.of(a1, a2));
        when(employeeRepository.findById(7L)).thenReturn(Optional.of(emp1));

        BlockPreviewDTO preview = blockingService.previewBlock(date, 7L);

        assertEquals(1, preview.affectedAppointments());
        assertEquals(List.of("Ana"), preview.clientNames());
    }

    @Test
    void createFullDayBlockShouldCancelAppointmentsWithDefaultReason() {
        Appointment appt1 = appointment(null, null, false);
        appt1.setDate(futureDate);

        when(appointmentRepository.findByProviderAndDate(provider, futureDate)).thenReturn(List.of(appt1));

        blockingService.createBlock(new BlockCreateDTO(futureDate, null, null, null, null), true);

        verify(appointmentRepository).save(appointmentCaptor.capture());
        Appointment cancelled = appointmentCaptor.getValue();

        assertTrue(cancelled.getCancelled());
        assertEquals("Día bloqueado.", cancelled.getCancellationReason());
        assertNotNull(cancelled.getCancelledAt());
        verify(blockRepository).save(any(Block.class));
    }

    @Test
    void createFullDayBlockShouldCancelAppointmentsWithCustomReason() {
        Appointment appt1 = appointment(null, null, false);
        appt1.setDate(futureDate);

        when(appointmentRepository.findByProviderAndDate(provider, futureDate)).thenReturn(List.of(appt1));

        blockingService.createBlock(new BlockCreateDTO(futureDate, null, null, "Power outage", null), true);

        verify(appointmentRepository).save(appointmentCaptor.capture());
        assertEquals("Power outage", appointmentCaptor.getValue().getCancellationReason());
    }

    @Test
    void createFullDayBlockShouldFailIfDateIsNotInTheFuture() {
        LocalDate pastDate = ZonedDateTime.now(ZONE).toLocalDate().minusDays(1);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> blockingService.createBlock(new BlockCreateDTO(pastDate, null, null, null, null), true));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertTrue(exception.getReason().contains("fechas pasadas"));
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void createFullDayBlockShouldNotifyClientsWithTelegramAndCountResults() {
        Appointment withTelegram = appointment(null, null, false);
        withTelegram.setDate(futureDate);
        withTelegram.setClientTelegramChatId(111L);
        Appointment telegramFails = appointment(null, null, false);
        telegramFails.setDate(futureDate);
        telegramFails.setClientTelegramChatId(222L);
        Appointment withoutTelegram = appointment(null, null, false);
        withoutTelegram.setDate(futureDate);

        when(appointmentRepository.findByProviderAndDate(provider, futureDate))
                .thenReturn(List.of(withTelegram, telegramFails, withoutTelegram));
        when(telegramNotificationService.sendCancellationNotice(eq(111L), any(), any())).thenReturn(true);
        when(telegramNotificationService.sendCancellationNotice(eq(222L), any(), any())).thenReturn(false);

        BlockResultDTO result = blockingService.createBlock(new BlockCreateDTO(futureDate, null, null, null, null), true);

        assertEquals(3, result.cancelled());
        assertEquals(1, result.notified());
        assertEquals(2, result.failed());
        verify(appointmentRepository, times(3)).save(any());
    }

    @Test
    void createFullDayBlockShouldKeepCancellingEvenIfNotificationThrows() {
        Appointment appt = appointment(null, null, false);
        appt.setDate(futureDate);
        appt.setClientTelegramChatId(111L);

        when(appointmentRepository.findByProviderAndDate(provider, futureDate)).thenReturn(List.of(appt));
        when(telegramNotificationService.sendCancellationNotice(eq(111L), any(), any()))
                .thenThrow(new RuntimeException("telegram down"));

        BlockResultDTO result = blockingService.createBlock(new BlockCreateDTO(futureDate, null, null, null, null), true);

        assertEquals(1, result.cancelled());
        assertEquals(0, result.notified());
        assertEquals(1, result.failed());
        verify(appointmentRepository).save(appointmentCaptor.capture());
        assertTrue(appointmentCaptor.getValue().getCancelled());
        verify(blockRepository).save(any(Block.class));
    }

    @Test
    void createFullDayBlockWithoutCancelExistingDoesNotNotify() {
        BlockResultDTO result = blockingService.createBlock(new BlockCreateDTO(futureDate, null, null, null, null), false);

        assertEquals(0, result.cancelled());
        assertEquals(0, result.notified());
        assertEquals(0, result.failed());
        verify(appointmentRepository, never()).save(any());
        verify(telegramNotificationService, never()).sendCancellationNotice(any(), any(), any());
        verify(blockRepository).save(any(Block.class));
    }

    @Test
    void getBlocksInRange_emptyRepoReturnsEmptyList() {
        when(blockRepository.findByProviderAndDateBetween(eq(provider), any(), any())).thenReturn(List.of());

        List<BlockDTO> result = blockingService.getBlocksInRange(LocalDate.now(), LocalDate.now().plusDays(7), null);
        assertTrue(result.isEmpty());
    }

    @Test
    void getBlocksInRange_returnsAllWhenEmployeeIdIsNull() {
        Block b = new Block(provider, null, LocalDate.of(2026, 5, 25), null, null, "x");
        when(blockRepository.findByProviderAndDateBetween(eq(provider), any(), any())).thenReturn(List.of(b));

        List<BlockDTO> result = blockingService.getBlocksInRange(
                LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 31), null);
        assertEquals(1, result.size());
        assertEquals(LocalDate.of(2026, 5, 25), result.get(0).date());
        assertTrue(result.get(0).fullDay());
    }

    @Test
    void getBlocksInRange_filtersByEmployeeId() {
        Employee emp = employee(7L);
        Employee other = employee(8L);
        Block global = new Block(provider, null, LocalDate.of(2026, 5, 10), null, null, null);
        Block forEmp = new Block(provider, emp, LocalDate.of(2026, 5, 20), null, null, null);
        Block otherEmp = new Block(provider, other, LocalDate.of(2026, 5, 25), null, null, null);

        when(blockRepository.findByProviderAndDateBetween(eq(provider), any(), any()))
                .thenReturn(List.of(global, forEmp, otherEmp));

        List<LocalDate> dates = blockingService.getBlocksInRange(
                LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 31), 7L).stream().map(BlockDTO::date).toList();
        assertTrue(dates.contains(LocalDate.of(2026, 5, 10)));
        assertTrue(dates.contains(LocalDate.of(2026, 5, 20)));
        assertFalse(dates.contains(LocalDate.of(2026, 5, 25)));
    }

    @Test
    void getBlocksInRange_returnsDtoWithEmployeeName() {
        Employee emp = employee(7L);
        emp.setName("Ana");
        Block b = new Block(provider, emp, LocalDate.of(2026, 5, 25), null, null, "vacaciones");
        when(blockRepository.findByProviderAndDateBetween(eq(provider), any(), any())).thenReturn(List.of(b));

        List<BlockDTO> result = blockingService.getBlocksInRange(
                LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 31), null);
        assertEquals(1, result.size());
        assertEquals("Ana", result.get(0).employeeName());
        assertEquals(7L, result.get(0).employeeId());
    }

    @Test
    void deleteBlock_existingBlockIsDeleted() {
        Block b = new Block(provider, null, LocalDate.of(2026, 5, 25), null, null, null);
        b.setId(33L);
        when(blockRepository.findById(33L)).thenReturn(Optional.of(b));

        blockingService.deleteBlock(33L);

        verify(blockRepository).delete(b);
    }

    @Test
    void deleteBlock_nonExistentReturns404() {
        when(blockRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> blockingService.deleteBlock(99L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void deleteBlock_belongingToAnotherProviderReturns403() {
        User other = new User();
        other.setId(2L);
        Block b = new Block(other, null, LocalDate.of(2026, 5, 25), null, null, null);
        b.setId(44L);
        when(blockRepository.findById(44L)).thenReturn(Optional.of(b));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> blockingService.deleteBlock(44L));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        verify(blockRepository, never()).delete(any());
    }

    @Test
    void createFullDayBlockForEmployee_cancelsOnlyThatEmployeeAndDedupsRedundantBlock() {
        Employee emp = employee(7L);
        Employee other = employee(8L);
        when(employeeRepository.findById(7L)).thenReturn(Optional.of(emp));

        Appointment forEmp = appointment("Ana", LocalTime.of(10, 0), false);
        forEmp.setEmployee(emp);
        Appointment forOther = appointment("Bob", LocalTime.of(11, 0), false);
        forOther.setEmployee(other);
        when(appointmentRepository.findByProviderAndDate(provider, futureDate)).thenReturn(List.of(forEmp, forOther));

        // Bloqueo redundante del mismo destinatario: debe borrarse antes de crear el nuevo.
        Block redundant = new Block(provider, emp, futureDate, null, null, "viejo");
        when(blockRepository.findByProviderAndDate(provider, futureDate)).thenReturn(List.of(redundant));

        BlockResultDTO result = blockingService.createBlock(
                new BlockCreateDTO(futureDate, null, null, "baja", 7L), true);

        assertEquals(1, result.cancelled()); // sólo el turno de Ana (emp 7), no el de Bob
        verify(appointmentRepository, times(1)).save(any());
        verify(blockRepository).deleteAll(any());
        verify(blockRepository).save(any(Block.class));
    }

    @Test
    void createBlock_employeeNotFound_throws404() {
        when(employeeRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> blockingService.createBlock(new BlockCreateDTO(futureDate, null, null, null, 99L), false));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void createBlock_employeeOfAnotherProvider_throws403() {
        User other = new User();
        other.setId(2L);
        Employee emp = new Employee();
        emp.setId(7L);
        emp.setUser(other);
        when(employeeRepository.findById(7L)).thenReturn(Optional.of(emp));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> blockingService.createBlock(new BlockCreateDTO(futureDate, null, null, null, 7L), false));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void createTimeRangeBlock_missingTimes_throws400() {
        // startTime null pero endTime no => no es día completo => entra al rango y reclama ambos tiempos.
        BlockCreateDTO dto = new BlockCreateDTO(futureDate, null, LocalTime.of(14, 0), "x", null);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> blockingService.createBlock(dto, false));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("obligatorias"));
    }

    private Appointment appointment(String clientName, LocalTime start, boolean cancelled) {
        Appointment a = new Appointment();
        a.setClientName(clientName);
        a.setDate(futureDate);
        a.setStartTime(start);
        a.setCancelled(cancelled);
        return a;
    }

    private Employee employee(Long id) {
        Employee e = new Employee();
        e.setId(id);
        e.setUser(provider);
        return e;
    }
}

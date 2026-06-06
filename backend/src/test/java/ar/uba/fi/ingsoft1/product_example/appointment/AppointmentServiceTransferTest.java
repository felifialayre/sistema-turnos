package ar.uba.fi.ingsoft1.product_example.appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.availability.LocalScheduleService;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.day.BlockedDayRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.timerange.BlockedTimeRangeRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.SlotHold;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.SlotHoldRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.ClientCancellationCounterService;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.RefundCalculator;
import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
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
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.catalog.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.employee.EmployeeAvailabilityConfigRepository;
import ar.uba.fi.ingsoft1.product_example.employee.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.notification.NotificationService;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfigRepository;
import ar.uba.fi.ingsoft1.product_example.telegram.TelegramBotService;
import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.UserRole;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTransferTest {

    @Mock private AppointmentRepository appointmentRepository;
    @Mock private BlockedDayRepository blockedDayRepository;
    @Mock private BlockedTimeRangeRepository blockedTimeRangeRepository;
    @Mock private CatalogServiceRepository catalogServiceRepository;
    @Mock private ScheduleConfigRepository scheduleConfigRepository;
    @Mock private UserRepository userRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private EmployeeAvailabilityConfigRepository availabilityRepository;
    @Mock private SlotHoldRepository slotHoldRepository;
    @Mock private ClientCancellationCounterService cancellationCounterService;
    @Mock private NotificationService notificationService;
    @Mock private TelegramBotService telegramBotService;
    @Mock private CurrentUserResolver currentUserResolver;
    @org.mockito.Spy private LocalScheduleService localScheduleService = new LocalScheduleService();
    @org.mockito.Spy private RefundCalculator refundCalculator = new RefundCalculator();

    @InjectMocks private AppointmentService appointmentService;

    private User provider;
    private User otherProvider;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(appointmentService, "frontendUrl", "http://localhost:20000");

        provider = new User();
        provider.setId(1L);
        provider.setUsername("prestador@test.com");
        provider.setRole(UserRole.ADMIN);

        otherProvider = new User();
        otherProvider.setId(2L);
        otherProvider.setUsername("otro@test.com");
        otherProvider.setRole(UserRole.ADMIN);

        JwtUserDetails details = new JwtUserDetails("prestador@test.com", UserRole.ADMIN, "x", "Pedro");
        Authentication auth = mock(Authentication.class);
        lenient().when(auth.getPrincipal()).thenReturn(details);
        SecurityContext ctx = mock(SecurityContext.class);
        lenient().when(ctx.getAuthentication()).thenReturn(auth);
        SecurityContextHolder.setContext(ctx);
        lenient().when(userRepository.findByUsername("prestador@test.com")).thenReturn(Optional.of(provider));
        lenient().when(currentUserResolver.get()).thenReturn(provider);
    }

    private Appointment pendingTransferAppointment(User owner, BigDecimal catalogPrice) {
        CatalogService svc = new CatalogService();
        svc.setId(10L);
        svc.setName("Corte");
        svc.setPrice(catalogPrice);

        Appointment a = new Appointment();
        a.setId(77L);
        a.setProvider(owner);
        a.setCatalogService(svc);
        a.setDate(LocalDate.of(2026, 6, 10));
        a.setStartTime(LocalTime.of(14, 0));
        a.setEndTime(LocalTime.of(14, 30));
        a.setClientName("Ana");
        a.setClientLastName("Gómez");
        a.setClientEmail("ana@mail.com");
        a.setPaymentMethod("TRANSFER");
        a.setPaymentStatus("PENDING");
        a.setAmountPaid(BigDecimal.ZERO);
        a.setCancelled(false);
        return a;
    }

    // -------- confirmTransfer --------

    @Test
    void confirmTransfer_setsFullPaidAndAmountFromCatalogPrice() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("1500"));
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        AppointmentDTO result = appointmentService.confirmTransfer(77L);

        assertEquals("FULL_PAID", a.getPaymentStatus());
        assertEquals(new BigDecimal("1500"), a.getAmountPaid());
        assertEquals(77L, result.id());
        verify(appointmentRepository).save(a);
    }

    @Test
    void confirmTransfer_amountPaidIsZeroWhenCatalogPriceIsNull() {
        Appointment a = pendingTransferAppointment(provider, null);
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        appointmentService.confirmTransfer(77L);

        assertEquals(BigDecimal.ZERO, a.getAmountPaid());
        assertEquals("FULL_PAID", a.getPaymentStatus());
    }

    @Test
    void confirmTransfer_invokesResolveTransferNotifications() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("500"));
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        appointmentService.confirmTransfer(77L);

        verify(notificationService).resolveTransferNotifications(77L);
    }

    @Test
    void confirmTransfer_sendsTelegramConfirmationWhenChatIdPresent() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("500"));
        a.setClientTelegramChatId(123456L);
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        appointmentService.confirmTransfer(77L);

        verify(telegramBotService).sendTransferConfirmedNotice(
                eqLong(123456L), eqAppointment(a), eqLink("http://localhost:20000/mis-turnos"));
    }

    @Test
    void confirmTransfer_doesNotSendTelegramWhenChatIdNull() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("500"));
        a.setClientTelegramChatId(null);
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        appointmentService.confirmTransfer(77L);

        verify(telegramBotService, never()).sendTransferConfirmedNotice(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void confirmTransfer_notFoundWhenAppointmentMissing() {
        when(appointmentRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> appointmentService.confirmTransfer(99L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void confirmTransfer_forbiddenWhenLoggedUserIsNotProvider() {
        Appointment a = pendingTransferAppointment(otherProvider, new BigDecimal("500"));
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> appointmentService.confirmTransfer(77L));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        verify(appointmentRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void confirmTransfer_conflictWhenAppointmentAlreadyCancelled() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("500"));
        a.setCancelled(true);
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> appointmentService.confirmTransfer(77L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertTrue(ex.getReason().toLowerCase().contains("cancelado"));
    }

    @Test
    void confirmTransfer_conflictWhenPaymentMethodIsNotTransfer() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("500"));
        a.setPaymentMethod("CASH");
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> appointmentService.confirmTransfer(77L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertTrue(ex.getReason().toLowerCase().contains("transferencia"));
    }

    @Test
    void confirmTransfer_conflictWhenPaymentStatusIsNotPending() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("500"));
        a.setPaymentStatus("FULL_PAID");
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> appointmentService.confirmTransfer(77L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    // -------- rejectTransfer --------

    @Test
    void rejectTransfer_cancelsWithProviderAndDefaultReasonWhenReasonBlank() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("500"));
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        appointmentService.rejectTransfer(77L, "  ");

        assertTrue(Boolean.TRUE.equals(a.getCancelled()));
        assertEquals("PROVIDER", a.getCancelledBy());
        assertEquals("Transferencia no recibida", a.getCancellationReason());
    }

    @Test
    void rejectTransfer_usesCustomReasonWhenProvided() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("500"));
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        appointmentService.rejectTransfer(77L, "no encontré el depósito");

        assertEquals("no encontré el depósito", a.getCancellationReason());
    }

    @Test
    void rejectTransfer_invokesResolveTransferNotifications() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("500"));
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        appointmentService.rejectTransfer(77L, null);

        verify(notificationService).resolveTransferNotifications(77L);
    }

    @Test
    void rejectTransfer_forbiddenWhenLoggedUserIsNotProvider() {
        Appointment a = pendingTransferAppointment(otherProvider, new BigDecimal("500"));
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> appointmentService.rejectTransfer(77L, "x"));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void rejectTransfer_conflictWhenAppointmentAlreadyCancelled() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("500"));
        a.setCancelled(true);
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> appointmentService.rejectTransfer(77L, null));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void rejectTransfer_conflictWhenPaymentMethodIsNotTransfer() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("500"));
        a.setPaymentMethod("CASH");
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> appointmentService.rejectTransfer(77L, "x"));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertTrue(ex.getReason().toLowerCase().contains("transferencia"));
        verify(appointmentRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectTransfer_conflictWhenPaymentStatusIsNotPending() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("500"));
        a.setPaymentStatus("FULL_PAID");
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> appointmentService.rejectTransfer(77L, "x"));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(appointmentRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectTransfer_notFoundWhenAppointmentMissing() {
        when(appointmentRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> appointmentService.rejectTransfer(99L, "x"));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void rejectTransfer_setsCancelledAtTimestamp() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("500"));
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        appointmentService.rejectTransfer(77L, "motivo");

        assertNotNull(a.getCancelledAt(), "rejectTransfer debe sellar cancelledAt para que la cancelación quede auditable");
    }

    // -------- Hold expirado bloquea la creación de turno (criterio 5 de TIDSG1-374) --------

    @Test
    void createPublicAppointment_expiredHold_throws410GoneAndDeletesHold() {
        SlotHold expired = mock(SlotHold.class);
        when(expired.isActive(org.mockito.ArgumentMatchers.any(java.time.LocalDateTime.class))).thenReturn(false);
        when(slotHoldRepository.findByToken("expired-token")).thenReturn(Optional.of(expired));

        AppointmentCreateDTO dto = new AppointmentCreateDTO(
                10L, null, java.time.LocalDate.of(2030, 6, 10), java.time.LocalTime.of(14, 0),
                "Ana", "Gómez", "ana@mail.com", "11111", null, null, null, null, "TRANSFER", "expired-token");

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> appointmentService.createPublicAppointment(provider, dto, "expired-token"));
        assertEquals(org.springframework.http.HttpStatus.GONE, ex.getStatusCode());
        verify(slotHoldRepository).delete(expired);
        verify(appointmentRepository, never()).save(org.mockito.ArgumentMatchers.any(Appointment.class));
    }

    @Test
    void createPublicAppointment_unknownHoldToken_throws410Gone() {
        when(slotHoldRepository.findByToken("missing-token")).thenReturn(Optional.empty());

        AppointmentCreateDTO dto = new AppointmentCreateDTO(
                10L, null, java.time.LocalDate.of(2030, 6, 10), java.time.LocalTime.of(14, 0),
                "Ana", "Gómez", "ana@mail.com", "11111", null, null, null, null, "TRANSFER", "missing-token");

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> appointmentService.createPublicAppointment(provider, dto, "missing-token"));
        assertEquals(org.springframework.http.HttpStatus.GONE, ex.getStatusCode());
        verify(appointmentRepository, never()).save(org.mockito.ArgumentMatchers.any(Appointment.class));
    }

    @Test
    void createPublicAppointment_holdForDifferentSlot_throws400BadRequest() {
        SlotHold hold = mock(SlotHold.class);
        User holdProvider = new User();
        holdProvider.setId(provider.getId());
        ar.uba.fi.ingsoft1.product_example.catalog.CatalogService holdService =
                new ar.uba.fi.ingsoft1.product_example.catalog.CatalogService();
        holdService.setId(10L);
        when(hold.isActive(org.mockito.ArgumentMatchers.any(java.time.LocalDateTime.class))).thenReturn(true);
        when(hold.getProvider()).thenReturn(holdProvider);
        when(hold.getCatalogService()).thenReturn(holdService);
        when(hold.getDate()).thenReturn(java.time.LocalDate.of(2030, 6, 10));
        when(hold.getStartTime()).thenReturn(java.time.LocalTime.of(9, 0));
        when(slotHoldRepository.findByToken("ok-token")).thenReturn(Optional.of(hold));

        // DTO pide otro horario distinto al del hold (14:00 vs 09:00)
        AppointmentCreateDTO dto = new AppointmentCreateDTO(
                10L, null, java.time.LocalDate.of(2030, 6, 10), java.time.LocalTime.of(14, 0),
                "Ana", "Gómez", "ana@mail.com", "11111", null, null, null, null, "TRANSFER", "ok-token");

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> appointmentService.createPublicAppointment(provider, dto, "ok-token"));
        assertEquals(org.springframework.http.HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(slotHoldRepository, never()).delete(org.mockito.ArgumentMatchers.any());
    }

    // -------- Resiliencia a fallos de Telegram (criterio "no bloquea el flujo principal") --------

    @Test
    void confirmTransfer_completesSuccessfullyEvenIfTelegramFails() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("1500"));
        a.setClientTelegramChatId(123456L);
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));
        org.mockito.Mockito.doThrow(new RuntimeException("Telegram caído"))
                .when(telegramBotService)
                .sendTransferConfirmedNotice(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());

        AppointmentDTO result = appointmentService.confirmTransfer(77L);

        assertEquals("FULL_PAID", a.getPaymentStatus());
        assertEquals(new BigDecimal("1500"), a.getAmountPaid());
        assertEquals(77L, result.id());
        verify(appointmentRepository).save(a);
        verify(notificationService).resolveTransferNotifications(77L);
    }

    @Test
    void confirmTransfer_completesSuccessfullyEvenIfNotificationServiceFails() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("1500"));
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));
        org.mockito.Mockito.doThrow(new RuntimeException("BD caída"))
                .when(notificationService).resolveTransferNotifications(77L);

        AppointmentDTO result = appointmentService.confirmTransfer(77L);

        assertEquals("FULL_PAID", a.getPaymentStatus());
        assertEquals(77L, result.id());
    }

    @Test
    void rejectTransfer_completesSuccessfullyEvenIfTelegramFails() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("500"));
        a.setClientTelegramChatId(123456L);
        provider.setPublicBookingUrl("http://localhost:20000/reservar/x");
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));
        org.mockito.Mockito.doThrow(new RuntimeException("Telegram caído"))
                .when(telegramBotService)
                .sendTransferRejectedNotice(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());

        appointmentService.rejectTransfer(77L, "no llegó");

        assertTrue(Boolean.TRUE.equals(a.getCancelled()));
        assertEquals("PROVIDER", a.getCancelledBy());
        assertEquals("no llegó", a.getCancellationReason());
        verify(appointmentRepository).save(a);
    }

    @Test
    void rejectTransfer_completesSuccessfullyEvenIfNotificationServiceFails() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("500"));
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));
        org.mockito.Mockito.doThrow(new RuntimeException("BD caída"))
                .when(notificationService).resolveTransferNotifications(77L);

        appointmentService.rejectTransfer(77L, null);

        assertTrue(Boolean.TRUE.equals(a.getCancelled()));
    }

    private static Long eqLong(Long v) { return org.mockito.ArgumentMatchers.eq(v); }
    private static Appointment eqAppointment(Appointment a) { return org.mockito.ArgumentMatchers.eq(a); }
    private static String eqLink(String s) { return org.mockito.ArgumentMatchers.eq(s); }
}

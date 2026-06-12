package ar.uba.fi.ingsoft1.product_example.appointment.payment;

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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.CancellationActor;
import ar.uba.fi.ingsoft1.product_example.appointment.PaymentMethod;
import ar.uba.fi.ingsoft1.product_example.appointment.PaymentStatus;
import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.notification.service.NotificationService;
import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;
import ar.uba.fi.ingsoft1.product_example.telegram.notification.TelegramNotificationService;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;

@ExtendWith(MockitoExtension.class)
class AppointmentPaymentServiceTransferTest {

    @Mock private AppointmentRepository appointmentRepository;
    @Mock private NotificationService notificationService;
    @Mock private TelegramNotificationService telegramNotificationService;
    @Mock private CurrentUserResolver currentUserResolver;

    @InjectMocks private AppointmentPaymentService paymentService;

    private User provider;
    private User otherProvider;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(paymentService, "frontendUrl", "http://localhost:20000");

        provider = new User();
        provider.setId(1L);
        provider.setUsername("prestador@test.com");
        provider.setRole(UserRole.ADMIN);

        otherProvider = new User();
        otherProvider.setId(2L);
        otherProvider.setUsername("otro@test.com");
        otherProvider.setRole(UserRole.ADMIN);

        lenient().when(currentUserResolver.getCurrentUser()).thenReturn(provider);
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
        a.setPaymentMethod(PaymentMethod.TRANSFER);
        a.setPaymentStatus(PaymentStatus.PENDING);
        a.setAmountPaid(BigDecimal.ZERO);
        a.setCancelled(false);
        return a;
    }

    // -------- confirmTransfer --------

    @Test
    void confirmTransfer_setsFullPaidAndAmountFromCatalogPrice() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("1500"));
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        AppointmentDTO result = paymentService.confirmTransfer(77L);

        assertEquals(PaymentStatus.FULL_PAID, a.getPaymentStatus());
        assertEquals(new BigDecimal("1500"), a.getAmountPaid());
        assertEquals(77L, result.id());
        verify(appointmentRepository).save(a);
    }

    @Test
    void confirmTransfer_amountPaidIsZeroWhenCatalogPriceIsNull() {
        Appointment a = pendingTransferAppointment(provider, null);
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        paymentService.confirmTransfer(77L);

        assertEquals(BigDecimal.ZERO, a.getAmountPaid());
        assertEquals(PaymentStatus.FULL_PAID, a.getPaymentStatus());
    }

    @Test
    void confirmTransfer_invokesResolveTransferNotifications() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("500"));
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        paymentService.confirmTransfer(77L);

        verify(notificationService).resolveTransferNotifications(77L);
    }

    @Test
    void confirmTransfer_sendsTelegramConfirmationWhenChatIdPresent() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("500"));
        a.setClientTelegramChatId(123456L);
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        paymentService.confirmTransfer(77L);

        verify(telegramNotificationService).sendTransferConfirmedNotice(
                eqLong(123456L), eqAppointment(a), eqLink("http://localhost:20000/mis-turnos"));
    }

    @Test
    void confirmTransfer_doesNotSendTelegramWhenChatIdNull() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("500"));
        a.setClientTelegramChatId(null);
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        paymentService.confirmTransfer(77L);

        verify(telegramNotificationService, never()).sendTransferConfirmedNotice(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void confirmTransfer_notFoundWhenAppointmentMissing() {
        when(appointmentRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> paymentService.confirmTransfer(99L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void confirmTransfer_forbiddenWhenLoggedUserIsNotProvider() {
        Appointment a = pendingTransferAppointment(otherProvider, new BigDecimal("500"));
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> paymentService.confirmTransfer(77L));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        verify(appointmentRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void confirmTransfer_conflictWhenAppointmentAlreadyCancelled() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("500"));
        a.setCancelled(true);
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> paymentService.confirmTransfer(77L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertTrue(ex.getReason().toLowerCase().contains("cancelado"));
    }

    @Test
    void confirmTransfer_conflictWhenPaymentMethodIsNotTransfer() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("500"));
        a.setPaymentMethod(PaymentMethod.CASH);
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> paymentService.confirmTransfer(77L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertTrue(ex.getReason().toLowerCase().contains("transferencia"));
    }

    @Test
    void confirmTransfer_conflictWhenPaymentStatusIsNotPending() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("500"));
        a.setPaymentStatus(PaymentStatus.FULL_PAID);
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> paymentService.confirmTransfer(77L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void confirmTransfer_completesSuccessfullyEvenIfTelegramFails() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("1500"));
        a.setClientTelegramChatId(123456L);
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));
        org.mockito.Mockito.doThrow(new RuntimeException("Telegram caído"))
                .when(telegramNotificationService)
                .sendTransferConfirmedNotice(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());

        AppointmentDTO result = paymentService.confirmTransfer(77L);

        assertEquals(PaymentStatus.FULL_PAID, a.getPaymentStatus());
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

        AppointmentDTO result = paymentService.confirmTransfer(77L);

        assertEquals(PaymentStatus.FULL_PAID, a.getPaymentStatus());
        assertEquals(77L, result.id());
    }

    // -------- rejectTransfer --------

    @Test
    void rejectTransfer_cancelsWithProviderAndDefaultReasonWhenReasonBlank() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("500"));
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        paymentService.rejectTransfer(77L, "  ");

        assertTrue(Boolean.TRUE.equals(a.getCancelled()));
        assertEquals(CancellationActor.PROVIDER, a.getCancelledBy());
        assertEquals("Transferencia no recibida", a.getCancellationReason());
    }

    @Test
    void rejectTransfer_usesCustomReasonWhenProvided() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("500"));
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        paymentService.rejectTransfer(77L, "no encontré el depósito");

        assertEquals("no encontré el depósito", a.getCancellationReason());
    }

    @Test
    void rejectTransfer_invokesResolveTransferNotifications() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("500"));
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        paymentService.rejectTransfer(77L, null);

        verify(notificationService).resolveTransferNotifications(77L);
    }

    @Test
    void rejectTransfer_forbiddenWhenLoggedUserIsNotProvider() {
        Appointment a = pendingTransferAppointment(otherProvider, new BigDecimal("500"));
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> paymentService.rejectTransfer(77L, "x"));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void rejectTransfer_conflictWhenAppointmentAlreadyCancelled() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("500"));
        a.setCancelled(true);
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> paymentService.rejectTransfer(77L, null));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void rejectTransfer_conflictWhenPaymentMethodIsNotTransfer() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("500"));
        a.setPaymentMethod(PaymentMethod.CASH);
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> paymentService.rejectTransfer(77L, "x"));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertTrue(ex.getReason().toLowerCase().contains("transferencia"));
        verify(appointmentRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectTransfer_conflictWhenPaymentStatusIsNotPending() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("500"));
        a.setPaymentStatus(PaymentStatus.FULL_PAID);
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> paymentService.rejectTransfer(77L, "x"));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(appointmentRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectTransfer_notFoundWhenAppointmentMissing() {
        when(appointmentRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> paymentService.rejectTransfer(99L, "x"));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void rejectTransfer_setsCancelledAtTimestamp() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("500"));
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));

        paymentService.rejectTransfer(77L, "motivo");

        assertNotNull(a.getCancelledAt(), "rejectTransfer debe sellar cancelledAt para que la cancelación quede auditable");
    }

    @Test
    void rejectTransfer_completesSuccessfullyEvenIfTelegramFails() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("500"));
        a.setClientTelegramChatId(123456L);
        provider.setPublicBookingUrl("http://localhost:20000/reservar/x");
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));
        org.mockito.Mockito.doThrow(new RuntimeException("Telegram caído"))
                .when(telegramNotificationService)
                .sendTransferRejectedNotice(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());

        paymentService.rejectTransfer(77L, "no llegó");

        assertTrue(Boolean.TRUE.equals(a.getCancelled()));
        assertEquals(CancellationActor.PROVIDER, a.getCancelledBy());
        assertEquals("no llegó", a.getCancellationReason());
        verify(appointmentRepository).save(a);
    }

    @Test
    void rejectTransfer_completesSuccessfullyEvenIfNotificationServiceFails() {
        Appointment a = pendingTransferAppointment(provider, new BigDecimal("500"));
        when(appointmentRepository.findById(77L)).thenReturn(Optional.of(a));
        org.mockito.Mockito.doThrow(new RuntimeException("BD caída"))
                .when(notificationService).resolveTransferNotifications(77L);

        paymentService.rejectTransfer(77L, null);

        assertTrue(Boolean.TRUE.equals(a.getCancelled()));
    }

    private static Long eqLong(Long v) { return org.mockito.ArgumentMatchers.eq(v); }
    private static Appointment eqAppointment(Appointment a) { return org.mockito.ArgumentMatchers.eq(a); }
    private static String eqLink(String s) { return org.mockito.ArgumentMatchers.eq(s); }
}

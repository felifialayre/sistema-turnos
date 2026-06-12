package ar.uba.fi.ingsoft1.product_example.appointment.payment;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.PaymentMethod;
import ar.uba.fi.ingsoft1.product_example.appointment.PaymentStatus;
import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.notification.service.NotificationService;
import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;
import ar.uba.fi.ingsoft1.product_example.telegram.notification.TelegramNotificationService;

@ExtendWith(MockitoExtension.class)
class AppointmentPaymentServiceUpdatePaymentTest {

    @Mock private AppointmentRepository appointmentRepository;
    @Mock private NotificationService notificationService;
    @Mock private TelegramNotificationService telegramNotificationService;
    @Mock private CurrentUserResolver currentUserResolver;

    @InjectMocks private AppointmentPaymentService paymentService;

    private Appointment basicAppointment() {
        Appointment a = new Appointment();
        a.setId(10L);
        a.setPaymentStatus(PaymentStatus.NONE);
        a.setAmountPaid(BigDecimal.ZERO);
        return a;
    }

    @Test
    void updatePayment_setsFullPaidAndAmountAndMethod() {
        Appointment a = basicAppointment();
        when(appointmentRepository.findById(10L)).thenReturn(Optional.of(a));
        when(appointmentRepository.save(a)).thenReturn(a);
        AppointmentPaymentUpdateDTO dto = new AppointmentPaymentUpdateDTO(
                PaymentStatus.FULL_PAID, new BigDecimal("1500"), PaymentMethod.TRANSFER);

        AppointmentDTO result = paymentService.updatePayment(10L, dto);

        assertEquals(PaymentStatus.FULL_PAID, a.getPaymentStatus());
        assertEquals(new BigDecimal("1500"), a.getAmountPaid());
        assertEquals(PaymentMethod.TRANSFER, a.getPaymentMethod());
        assertNotNull(result);
    }

    @Test
    void updatePayment_setsDepositPaidWithPartialAmount() {
        Appointment a = basicAppointment();
        when(appointmentRepository.findById(10L)).thenReturn(Optional.of(a));
        when(appointmentRepository.save(a)).thenReturn(a);
        AppointmentPaymentUpdateDTO dto = new AppointmentPaymentUpdateDTO(
                PaymentStatus.DEPOSIT_PAID, new BigDecimal("500"), PaymentMethod.CARD);

        paymentService.updatePayment(10L, dto);

        assertEquals(PaymentStatus.DEPOSIT_PAID, a.getPaymentStatus());
        assertEquals(new BigDecimal("500"), a.getAmountPaid());
        assertEquals(PaymentMethod.CARD, a.getPaymentMethod());
    }

    @Test
    void updatePayment_fullPaidWithNullAmount_autoSetsAmountFromCatalogPrice() {
        Appointment a = basicAppointment();
        CatalogService svc = new CatalogService();
        svc.setPrice(new BigDecimal("2000"));
        a.setCatalogService(svc);
        when(appointmentRepository.findById(10L)).thenReturn(Optional.of(a));
        when(appointmentRepository.save(a)).thenReturn(a);
        AppointmentPaymentUpdateDTO dto = new AppointmentPaymentUpdateDTO(PaymentStatus.FULL_PAID, null, null);

        paymentService.updatePayment(10L, dto);

        assertEquals(new BigDecimal("2000"), a.getAmountPaid());
    }

    @Test
    void updatePayment_fullPaidWithNullAmountAndNoCatalog_keepsExistingAmount() {
        Appointment a = basicAppointment();
        a.setAmountPaid(new BigDecimal("777"));
        when(appointmentRepository.findById(10L)).thenReturn(Optional.of(a));
        when(appointmentRepository.save(a)).thenReturn(a);
        AppointmentPaymentUpdateDTO dto = new AppointmentPaymentUpdateDTO(PaymentStatus.FULL_PAID, null, null);

        paymentService.updatePayment(10L, dto);

        assertEquals(new BigDecimal("777"), a.getAmountPaid());
    }

    @Test
    void updatePayment_nullFieldsKeepExistingValues() {
        Appointment a = basicAppointment();
        a.setPaymentStatus(PaymentStatus.DEPOSIT_PAID);
        a.setAmountPaid(new BigDecimal("250"));
        a.setPaymentMethod(PaymentMethod.CASH);
        when(appointmentRepository.findById(10L)).thenReturn(Optional.of(a));
        when(appointmentRepository.save(a)).thenReturn(a);
        AppointmentPaymentUpdateDTO dto = new AppointmentPaymentUpdateDTO(null, null, null);

        paymentService.updatePayment(10L, dto);

        assertEquals(PaymentStatus.DEPOSIT_PAID, a.getPaymentStatus());
        assertEquals(new BigDecimal("250"), a.getAmountPaid());
        assertEquals(PaymentMethod.CASH, a.getPaymentMethod());
    }

    @Test
    void updatePayment_appointmentNotFound_throws404() {
        when(appointmentRepository.findById(99L)).thenReturn(Optional.empty());
        AppointmentPaymentUpdateDTO dto = new AppointmentPaymentUpdateDTO(PaymentStatus.FULL_PAID, null, null);

        org.springframework.web.server.ResponseStatusException ex = assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> paymentService.updatePayment(99L, dto));
        assertEquals(org.springframework.http.HttpStatus.NOT_FOUND, ex.getStatusCode());
        assertEquals("Turno no encontrado: 99", ex.getReason());
        verify(appointmentRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void updatePayment_onlyAmountPaid_updatesAmountWithoutTouchingStatus() {
        Appointment a = basicAppointment();
        a.setPaymentStatus(PaymentStatus.DEPOSIT_PAID);
        a.setAmountPaid(new BigDecimal("200"));
        when(appointmentRepository.findById(10L)).thenReturn(Optional.of(a));
        when(appointmentRepository.save(a)).thenReturn(a);
        AppointmentPaymentUpdateDTO dto = new AppointmentPaymentUpdateDTO(null, new BigDecimal("400"), null);

        paymentService.updatePayment(10L, dto);

        assertEquals(PaymentStatus.DEPOSIT_PAID, a.getPaymentStatus());
        assertEquals(new BigDecimal("400"), a.getAmountPaid());
    }
}

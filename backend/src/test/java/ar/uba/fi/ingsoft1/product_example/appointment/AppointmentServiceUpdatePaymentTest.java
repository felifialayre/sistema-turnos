package ar.uba.fi.ingsoft1.product_example.appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.availability.LocalScheduleService;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.day.BlockedDayRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.timerange.BlockedTimeRangeRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.SlotHoldRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.ClientCancellationCounterService;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.RefundCalculator;
import ar.uba.fi.ingsoft1.product_example.appointment.payment.AppointmentPaymentUpdateDTO;
import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;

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

import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.repository.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeAvailabilityConfigRepository;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.notification.service.NotificationService;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfigRepository;
import ar.uba.fi.ingsoft1.product_example.telegram.notification.TelegramNotificationService;
import ar.uba.fi.ingsoft1.product_example.user.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceUpdatePaymentTest {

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
    @Mock private TelegramNotificationService telegramNotificationService;
    @Mock private CurrentUserResolver currentUserResolver;
    @org.mockito.Spy private LocalScheduleService localScheduleService = new LocalScheduleService();
    @org.mockito.Spy private RefundCalculator refundCalculator = new RefundCalculator();

    @InjectMocks private AppointmentService appointmentService;

    private Appointment basicAppointment() {
        Appointment a = new Appointment();
        a.setId(10L);
        a.setPaymentStatus("NONE");
        a.setAmountPaid(BigDecimal.ZERO);
        return a;
    }

    @Test
    void updatePayment_setsFullPaidAndAmountAndMethod() {
        Appointment a = basicAppointment();
        when(appointmentRepository.findById(10L)).thenReturn(Optional.of(a));
        when(appointmentRepository.save(a)).thenReturn(a);
        AppointmentPaymentUpdateDTO dto = new AppointmentPaymentUpdateDTO(
                "FULL_PAID", new BigDecimal("1500"), "TRANSFER");

        AppointmentDTO result = appointmentService.updatePayment(10L, dto);

        assertEquals("FULL_PAID", a.getPaymentStatus());
        assertEquals(new BigDecimal("1500"), a.getAmountPaid());
        assertEquals("TRANSFER", a.getPaymentMethod());
        assertNotNull(result);
    }

    @Test
    void updatePayment_setsDepositPaidWithPartialAmount() {
        Appointment a = basicAppointment();
        when(appointmentRepository.findById(10L)).thenReturn(Optional.of(a));
        when(appointmentRepository.save(a)).thenReturn(a);
        AppointmentPaymentUpdateDTO dto = new AppointmentPaymentUpdateDTO(
                "DEPOSIT_PAID", new BigDecimal("500"), "CARD");

        appointmentService.updatePayment(10L, dto);

        assertEquals("DEPOSIT_PAID", a.getPaymentStatus());
        assertEquals(new BigDecimal("500"), a.getAmountPaid());
        assertEquals("CARD", a.getPaymentMethod());
    }

    @Test
    void updatePayment_fullPaidWithNullAmount_autoSetsAmountFromCatalogPrice() {
        Appointment a = basicAppointment();
        CatalogService svc = new CatalogService();
        svc.setPrice(new BigDecimal("2000"));
        a.setCatalogService(svc);
        when(appointmentRepository.findById(10L)).thenReturn(Optional.of(a));
        when(appointmentRepository.save(a)).thenReturn(a);
        AppointmentPaymentUpdateDTO dto = new AppointmentPaymentUpdateDTO("FULL_PAID", null, null);

        appointmentService.updatePayment(10L, dto);

        assertEquals(new BigDecimal("2000"), a.getAmountPaid());
    }

    @Test
    void updatePayment_fullPaidWithNullAmountAndNoCatalog_keepsExistingAmount() {
        Appointment a = basicAppointment();
        a.setAmountPaid(new BigDecimal("777"));
        when(appointmentRepository.findById(10L)).thenReturn(Optional.of(a));
        when(appointmentRepository.save(a)).thenReturn(a);
        AppointmentPaymentUpdateDTO dto = new AppointmentPaymentUpdateDTO("FULL_PAID", null, null);

        appointmentService.updatePayment(10L, dto);

        assertEquals(new BigDecimal("777"), a.getAmountPaid());
    }

    @Test
    void updatePayment_nullFieldsKeepExistingValues() {
        Appointment a = basicAppointment();
        a.setPaymentStatus("DEPOSIT_PAID");
        a.setAmountPaid(new BigDecimal("250"));
        a.setPaymentMethod("CASH");
        when(appointmentRepository.findById(10L)).thenReturn(Optional.of(a));
        when(appointmentRepository.save(a)).thenReturn(a);
        AppointmentPaymentUpdateDTO dto = new AppointmentPaymentUpdateDTO(null, null, null);

        appointmentService.updatePayment(10L, dto);

        assertEquals("DEPOSIT_PAID", a.getPaymentStatus());
        assertEquals(new BigDecimal("250"), a.getAmountPaid());
        assertEquals("CASH", a.getPaymentMethod());
    }

    @Test
    void updatePayment_appointmentNotFound_throws404() {
        when(appointmentRepository.findById(99L)).thenReturn(Optional.empty());
        AppointmentPaymentUpdateDTO dto = new AppointmentPaymentUpdateDTO("FULL_PAID", null, null);

        org.springframework.web.server.ResponseStatusException ex = assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> appointmentService.updatePayment(99L, dto));
        assertEquals(org.springframework.http.HttpStatus.NOT_FOUND, ex.getStatusCode());
        assertEquals("Appointment not found: 99", ex.getReason());
        verify(appointmentRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void updatePayment_onlyAmountPaid_updatesAmountWithoutTouchingStatus() {
        Appointment a = basicAppointment();
        a.setPaymentStatus("DEPOSIT_PAID");
        a.setAmountPaid(new BigDecimal("200"));
        when(appointmentRepository.findById(10L)).thenReturn(Optional.of(a));
        when(appointmentRepository.save(a)).thenReturn(a);
        AppointmentPaymentUpdateDTO dto = new AppointmentPaymentUpdateDTO(null, new BigDecimal("400"), null);

        appointmentService.updatePayment(10L, dto);

        assertEquals("DEPOSIT_PAID", a.getPaymentStatus());
        assertEquals(new BigDecimal("400"), a.getAmountPaid());
    }
}

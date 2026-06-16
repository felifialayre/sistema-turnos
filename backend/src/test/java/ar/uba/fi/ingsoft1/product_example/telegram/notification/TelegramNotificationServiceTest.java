package ar.uba.fi.ingsoft1.product_example.telegram.notification;

import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.telegram.client.TelegramApiClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TelegramNotificationServiceTest {

    @Mock
    private TelegramApiClient apiClient;

    @InjectMocks
    private TelegramNotificationService notificationService;

    // ==================== TESTS: Appointment Confirmation  ====================

    @Test
    void sendAppointmentConfirmationSendsCorrectMessage() {
        Appointment appointment = createMockAppointment();

        notificationService.sendAppointmentConfirmation(123456L, appointment, "http://localhost/mis-turnos");

        verify(apiClient).sendMessage(eq(123456L), argThat(text ->
                text.contains("Reserva Confirmada") &&
                text.contains("Corte de pelo") &&
                text.contains("2026-06-01") &&
                text.contains("10:00") &&
                text.contains("Carlos") &&
                text.contains("http://localhost/mis-turnos")
        ));
    }

    @Test
    void sendAppointmentConfirmationDoesNothingWhenChatIdIsNull() {
        Appointment appointment = createMockAppointment();
        notificationService.sendAppointmentConfirmation(null, appointment, "http://localhost/mis-turnos");
        verify(apiClient, never()).sendMessage(any(), anyString());
    }

    @Test
    void sendAppointmentConfirmationHandlesNullServiceAndEmployee() {
        Appointment appointment = new Appointment();
        appointment.setDate(LocalDate.of(2026, 6, 1));
        appointment.setStartTime(LocalTime.of(10, 0));

        notificationService.sendAppointmentConfirmation(123456L, appointment, "http://localhost/mis-turnos");

        verify(apiClient).sendMessage(eq(123456L), argThat(text ->
                text.contains("Servicio") &&
                text.contains("Asignado automáticamente")
        ));
    }

    // ==================== TESTS: Appointment Cancelation ====================

    @Test
    void sendCancellationNoticeSendsCorrectMessage() {
        Appointment appointment = createMockAppointment();
        appointment.setClientName("María");
        when(apiClient.sendMessage(anyLong(), anyString())).thenReturn(true);

        boolean result = notificationService.sendCancellationNotice(123456L, appointment, "http://localhost/reservar");

        assertTrue(result);
        verify(apiClient).sendMessage(eq(123456L), argThat(text ->
                text.contains("Turno Cancelado") &&
                text.contains("María") &&
                text.contains("Corte de pelo") &&
                text.contains("2026-06-01") &&
                text.contains("10:00") &&
                text.contains("http://localhost/reservar")
        ));
    }

    @Test
    void sendCancellationNoticeReturnsFalseWhenChatIdIsNull() {
        Appointment appointment = createMockAppointment();
        boolean result = notificationService.sendCancellationNotice(null, appointment, "http://localhost/reservar");
        assertFalse(result);
        verify(apiClient, never()).sendMessage(any(), anyString());
    }

    // ==================== TESTS: Transfers (Pending, Confirmed, Rejected)  ====================

    @Test
    void sendTransferPendingNoticeIncludesServiceDateTimeAndLink() {
        Appointment appointment = createMockAppointment();
        when(apiClient.sendMessage(anyLong(), anyString())).thenReturn(true);

        boolean result = notificationService.sendTransferPendingNotice(123456L, appointment, "http://localhost:20000/mis-turnos");

        assertTrue(result);
        verify(apiClient).sendMessage(eq(123456L), argThat(text ->
                text.contains("Corte de pelo") &&
                text.contains("2026-06-01") &&
                text.contains("10:00") &&
                text.contains("http://localhost:20000/mis-turnos") &&
                text.contains("pendiente")
        ));
    }

    @Test
    void sendTransferConfirmedNoticeIncludesServiceDateTimeAndMisTurnosLink() {
        Appointment appointment = createMockAppointment();
        when(apiClient.sendMessage(anyLong(), anyString())).thenReturn(true);

        notificationService.sendTransferConfirmedNotice(123456L, appointment, "http://localhost:20000/mis-turnos");

        verify(apiClient).sendMessage(eq(123456L), argThat(text ->
                text.contains("Reserva confirmada") &&
                text.contains("Corte de pelo") &&
                text.contains("2026-06-01") &&
                text.contains("10:00") &&
                text.contains("http://localhost:20000/mis-turnos")
        ));
    }

    @Test
    void sendTransferRejectedNoticeIncludesReasonWhenPresent() {
        Appointment appointment = createMockAppointment();
        when(apiClient.sendMessage(anyLong(), anyString())).thenReturn(true);

        notificationService.sendTransferRejectedNotice(123456L, appointment, "no encontré el depósito", "http://localhost:20000/reservar/x");

        verify(apiClient).sendMessage(eq(123456L), argThat(text ->
                text.contains("Reserva rechazada") &&
                text.contains("Corte de pelo") &&
                text.contains("motivo: no encontré el depósito") &&
                text.contains("http://localhost:20000/reservar/x")
        ));
    }

    @Test
    void sendTransferRejectedNoticeOmitsReasonWhenBlank() {
        Appointment appointment = createMockAppointment();
        when(apiClient.sendMessage(anyLong(), anyString())).thenReturn(true);

        notificationService.sendTransferRejectedNotice(123456L, appointment, "   ", "http://localhost:20000/reservar/x");

        verify(apiClient).sendMessage(eq(123456L), argThat(text -> !text.contains("motivo:")));
    }

    // ==================== HELPER METHODS ====================

    private Appointment createMockAppointment() {
        CatalogService service = new CatalogService();
        service.setId(1L);
        service.setName("Corte de pelo");

        Employee employee = new Employee();
        employee.setId(1L);
        employee.setName("Carlos");

        Appointment appointment = new Appointment();
        appointment.setId(1L);
        appointment.setCatalogService(service);
        appointment.setEmployee(employee);
        appointment.setDate(LocalDate.of(2026, 6, 1));
        appointment.setStartTime(LocalTime.of(10, 0));
        appointment.setEndTime(LocalTime.of(10, 30));
        appointment.setClientName("Juan");
        appointment.setClientEmail("juan@test.com");

        return appointment;
    }
}
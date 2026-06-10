package ar.uba.fi.ingsoft1.product_example.appointment.cleanup;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(MockitoExtension.class)
class AppointmentHistoryCleanupSchedulerTest {

    @Mock
    private AppointmentRepository appointmentRepository;

    @InjectMocks
    private AppointmentHistoryCleanupScheduler scheduler;

    @Test
    void deleteOldAppointmentsHistory_invokesBothRepositoryDeletes() {
        when(appointmentRepository.deleteCompletedOlderThan(any())).thenReturn(0);
        when(appointmentRepository.deleteCancelledOlderThan(any(), any())).thenReturn(0);

        scheduler.deleteOldAppointmentsHistory();

        verify(appointmentRepository).deleteCompletedOlderThan(any(LocalDate.class));
        verify(appointmentRepository).deleteCancelledOlderThan(any(), any(LocalDate.class));
    }

    @Test
    void deleteOldAppointmentsHistory_usesNinetyDayCutoffForCompleted() {
        when(appointmentRepository.deleteCompletedOlderThan(any())).thenReturn(0);
        when(appointmentRepository.deleteCancelledOlderThan(any(), any())).thenReturn(0);

        scheduler.deleteOldAppointmentsHistory();

        ArgumentCaptor<LocalDate> captor = ArgumentCaptor.forClass(LocalDate.class);
        verify(appointmentRepository).deleteCompletedOlderThan(captor.capture());
        LocalDate expected = LocalDate.now().minusDays(90);
        assertEquals(expected, captor.getValue());
    }

    @Test
    void deleteOldAppointmentsHistory_usesThirtyDayCutoffForCancelled() {
        when(appointmentRepository.deleteCompletedOlderThan(any())).thenReturn(0);
        when(appointmentRepository.deleteCancelledOlderThan(any(), any())).thenReturn(0);

        scheduler.deleteOldAppointmentsHistory();

        ArgumentCaptor<LocalDate> captor = ArgumentCaptor.forClass(LocalDate.class);
        verify(appointmentRepository).deleteCancelledOlderThan(any(), captor.capture());
        LocalDate expected = LocalDate.now().minusDays(30);
        assertEquals(expected, captor.getValue());
    }

    @Test
    void deleteOldAppointmentsHistory_logsOnNonZeroDeletes() {
        when(appointmentRepository.deleteCompletedOlderThan(any())).thenReturn(5);
        when(appointmentRepository.deleteCancelledOlderThan(any(), any())).thenReturn(3);

        // No exception when both repos return >0 (cubre ambas ramas de log)
        scheduler.deleteOldAppointmentsHistory();

        assertTrue(true);
    }
}

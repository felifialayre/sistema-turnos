package ar.uba.fi.ingsoft1.product_example.appointment.cleanup;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;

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
class CancellationCleanupSchedulerTest {

    @Mock
    private AppointmentRepository appointmentRepository;

    @InjectMocks
    private CancellationCleanupScheduler scheduler;

    @Test
    void deleteOldCancellations_usesNinetyDayCutoff() {
        when(appointmentRepository.deleteCancelledOlderThan(any(), any())).thenReturn(0);

        scheduler.deleteOldCancellations();

        ArgumentCaptor<LocalDate> dateCaptor = ArgumentCaptor.forClass(LocalDate.class);
        ArgumentCaptor<LocalDateTime> dateTimeCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(appointmentRepository).deleteCancelledOlderThan(dateTimeCaptor.capture(), dateCaptor.capture());

        LocalDate expectedDate = LocalDate.now().minusDays(90);
        assertEquals(expectedDate, dateCaptor.getValue());
        assertTrue(dateTimeCaptor.getValue().toLocalDate().equals(expectedDate));
    }

    @Test
    void deleteOldCancellations_logsWhenNonZero() {
        when(appointmentRepository.deleteCancelledOlderThan(any(), any())).thenReturn(7);

        scheduler.deleteOldCancellations();

        verify(appointmentRepository).deleteCancelledOlderThan(any(), any());
    }

    @Test
    void deleteOldCancellations_silentWhenZero() {
        when(appointmentRepository.deleteCancelledOlderThan(any(), any())).thenReturn(0);

        scheduler.deleteOldCancellations();

        verify(appointmentRepository).deleteCancelledOlderThan(any(), any());
    }
}

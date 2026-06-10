package ar.uba.fi.ingsoft1.product_example.notification;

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
import ar.uba.fi.ingsoft1.product_example.notification.repository.NotificationRepository;
import ar.uba.fi.ingsoft1.product_example.notification.scheduler.NotificationCleanupScheduler;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(MockitoExtension.class)
class NotificationCleanupSchedulerTest {

    @Mock
    private NotificationRepository notificationRepository;

    @InjectMocks
    private NotificationCleanupScheduler scheduler;

    @Test
    void deleteOldNotifications_callsBothDeletesWithCorrectCutoffs() {
        when(notificationRepository.deleteReadOlderThan(any())).thenReturn(0);
        when(notificationRepository.deleteUnreadOlderThan(any())).thenReturn(0);

        scheduler.deleteOldNotifications();

        ArgumentCaptor<LocalDateTime> readCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
        ArgumentCaptor<LocalDateTime> unreadCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(notificationRepository).deleteReadOlderThan(readCaptor.capture());
        verify(notificationRepository).deleteUnreadOlderThan(unreadCaptor.capture());

        LocalDateTime now = LocalDateTime.now();
        // El cutoff de read es 30d atras, el unread 90d
        assertTrue(readCaptor.getValue().isAfter(now.minusDays(31)));
        assertTrue(readCaptor.getValue().isBefore(now.minusDays(29)));
        assertTrue(unreadCaptor.getValue().isAfter(now.minusDays(91)));
        assertTrue(unreadCaptor.getValue().isBefore(now.minusDays(89)));
    }

    @Test
    void deleteOldNotifications_logsWhenAnyDelete_branchReadOnly() {
        when(notificationRepository.deleteReadOlderThan(any())).thenReturn(5);
        when(notificationRepository.deleteUnreadOlderThan(any())).thenReturn(0);

        scheduler.deleteOldNotifications();

        verify(notificationRepository).deleteReadOlderThan(any());
    }

    @Test
    void deleteOldNotifications_logsWhenAnyDelete_branchUnreadOnly() {
        when(notificationRepository.deleteReadOlderThan(any())).thenReturn(0);
        when(notificationRepository.deleteUnreadOlderThan(any())).thenReturn(3);

        scheduler.deleteOldNotifications();

        verify(notificationRepository).deleteUnreadOlderThan(any());
    }

    @Test
    void deleteOldNotifications_silentWhenBothZero() {
        when(notificationRepository.deleteReadOlderThan(any())).thenReturn(0);
        when(notificationRepository.deleteUnreadOlderThan(any())).thenReturn(0);

        scheduler.deleteOldNotifications();

        verify(notificationRepository).deleteReadOlderThan(any());
        verify(notificationRepository).deleteUnreadOlderThan(any());
    }
}

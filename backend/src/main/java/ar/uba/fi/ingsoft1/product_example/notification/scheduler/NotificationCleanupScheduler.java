package ar.uba.fi.ingsoft1.product_example.notification.scheduler;

import ar.uba.fi.ingsoft1.product_example.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationCleanupScheduler {

    private static final long READ_RETENTION_DAYS   = 30;
    private static final long UNREAD_RETENTION_DAYS = 90;

    private final NotificationRepository notificationRepository;

    @Scheduled(cron = "0 0 3 * * *")
    @Transactional
    public void deleteOldNotifications() {
        LocalDateTime readCutoff   = LocalDateTime.now().minusDays(READ_RETENTION_DAYS);
        LocalDateTime unreadCutoff = LocalDateTime.now().minusDays(UNREAD_RETENTION_DAYS);

        int deletedRead   = notificationRepository.deleteReadOlderThan(readCutoff);
        int deletedUnread = notificationRepository.deleteUnreadOlderThan(unreadCutoff);

        if (deletedRead > 0 || deletedUnread > 0) {
            log.info("Notification cleanup: deleted {} read (>{}d) and {} unread (>{}d) notifications.",
                    deletedRead, READ_RETENTION_DAYS, deletedUnread, UNREAD_RETENTION_DAYS);
        }
    }
}
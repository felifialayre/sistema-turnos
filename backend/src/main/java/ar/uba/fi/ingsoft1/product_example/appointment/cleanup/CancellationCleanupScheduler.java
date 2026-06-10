package ar.uba.fi.ingsoft1.product_example.appointment.cleanup;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class CancellationCleanupScheduler {

    private final AppointmentRepository appointmentRepository;

    private static final long RETENTION_DAYS = 90;

    @Scheduled(cron = "0 30 3 * * *")
    @Transactional
    public void deleteOldCancellations() {
        LocalDateTime cutoff     = LocalDateTime.now().minusDays(RETENTION_DAYS);
        LocalDate     cutoffDate = LocalDate.now().minusDays(RETENTION_DAYS);

        int deleted = appointmentRepository.deleteCancelledOlderThan(cutoff, cutoffDate);
        if (deleted > 0) {
            log.info("Cancellation cleanup: deleted {} cancelled appointments older than {} days.",
                    deleted, RETENTION_DAYS);
        }
    }
}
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
public class AppointmentHistoryCleanupScheduler {

    private final AppointmentRepository appointmentRepository;

    @Scheduled(cron = "0 0 3 * * *")
    @Transactional
    public void deleteOldAppointmentsHistory() {
        long completedRetentionDays = 90;
        long cancelledRetentionDays = 30;

        LocalDate completedCutoffDate = LocalDate.now().minusDays(completedRetentionDays);
        
        LocalDate cancelledCutoffDate = LocalDate.now().minusDays(cancelledRetentionDays);
        LocalDateTime cancelledCutoffDateTime = LocalDateTime.now().minusDays(cancelledRetentionDays);

        int deletedCompleted = appointmentRepository.deleteCompletedOlderThan(completedCutoffDate);
        if (deletedCompleted > 0) {
            log.info("Historial de turnos: se eliminaron {} turnos completados anteriores a {} días (antes de {}).",
                    deletedCompleted, completedRetentionDays, completedCutoffDate);
        }

        int deletedCancelled = appointmentRepository.deleteCancelledOlderThan(cancelledCutoffDateTime, cancelledCutoffDate);
        if (deletedCancelled > 0) {
            log.info("Historial de turnos: se eliminaron {} turnos cancelados anteriores a {} días.",
                    deletedCancelled, cancelledRetentionDays);
        }
    }
}
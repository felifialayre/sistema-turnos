package ar.uba.fi.ingsoft1.product_example.schedule.jobs;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class ScheduleMaintenanceTask {

    @Scheduled(cron = "0 0 0 * * ?")
    public void performNightlyScheduleMaintenance() {
        log.info("Iniciando tarea de mantenimiento de agendas en segundo plano...");
        try {
            log.info("Mantenimiento de agendas finalizado con éxito.");
        } catch (Exception e) {
            log.error("Error durante la ejecución de la tarea de mantenimiento de agendas", e);
        }
    }
}
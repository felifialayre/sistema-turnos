package ar.uba.fi.ingsoft1.product_example.schedule.event;

import ar.uba.fi.ingsoft1.product_example.catalog.event.CatalogServiceCreatedEvent;
import ar.uba.fi.ingsoft1.product_example.catalog.event.CatalogServiceDeletedEvent;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ScheduleEventListener {

    private final ScheduleService scheduleService;

    @EventListener
    public void handleCatalogServiceCreated(CatalogServiceCreatedEvent event) {
        scheduleService.createDefaultSchedule(event.getCatalogService());
    }

    @EventListener
    public void handleCatalogServiceDeleted(CatalogServiceDeletedEvent event) {
        scheduleService.deleteSchedulesByService(event.getCatalogService());
    }
}
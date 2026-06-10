package ar.uba.fi.ingsoft1.product_example.schedule.strategy;

import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfig;
import org.springframework.stereotype.Component;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Component
public class DefaultBusinessHoursStrategy implements ScheduleGeneratorStrategy {

    @Override
    public List<ScheduleConfig> generateDefaults(CatalogService service) {
        List<ScheduleConfig> defaultSchedules = new ArrayList<>();
        for (int i = 1; i <= 7; i++) {
            boolean isWeekend = (i == 6 || i == 7);
            ScheduleConfig sc = new ScheduleConfig(
                    null, 
                    service, 
                    i, 
                    !isWeekend,
                    LocalTime.of(9, 0), 
                    LocalTime.of(18, 0), 
                    service.getDurationMinutes(), 
                    0
            );
            defaultSchedules.add(sc);
        }
        return defaultSchedules;
    }
}
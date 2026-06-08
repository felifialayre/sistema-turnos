package ar.uba.fi.ingsoft1.product_example.schedule.strategy;

import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfig;
import java.util.List;

public interface ScheduleGeneratorStrategy {
    List<ScheduleConfig> generateDefaults(CatalogService service);
}
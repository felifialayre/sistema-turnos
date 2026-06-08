package ar.uba.fi.ingsoft1.product_example.schedule;

import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ScheduleConfigRepository extends JpaRepository<ScheduleConfig, Long> {
    List<ScheduleConfig> findByCatalogServiceOrderByDayOfWeekAsc(CatalogService catalogService);
}
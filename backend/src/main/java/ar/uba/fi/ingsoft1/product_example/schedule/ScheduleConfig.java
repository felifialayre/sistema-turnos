package ar.uba.fi.ingsoft1.product_example.schedule;

import ar.uba.fi.ingsoft1.product_example.catalog.CatalogService;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalTime;

@Entity
@Table(name = "schedule_configs")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleConfig {
    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "catalog_service_id", nullable = false)
    private CatalogService catalogService;

    @Column(nullable = false)
    private Integer dayOfWeek;

    @Column(nullable = false)
    private Boolean active;

    @Column(nullable = false)
    private LocalTime startTime;

    @Column(nullable = false)
    private LocalTime endTime;

    @Column(nullable = false)
    private Integer slotDurationMinutes;

    @Column(nullable = false)
    private Integer pauseMinutes;

    @Column(name = "has_break")
    private Boolean hasBreak;

    @Column(name = "break_start_time")
    private LocalTime breakStartTime;

    @Column(name = "break_end_time")
    private LocalTime breakEndTime;

    public ScheduleConfig(Long id, CatalogService catalogService, Integer dayOfWeek, Boolean active, 
                          LocalTime startTime, LocalTime endTime, Integer slotDurationMinutes, Integer pauseMinutes) {
        this.id = id;
        this.catalogService = catalogService;
        this.dayOfWeek = dayOfWeek;
        this.active = active;
        this.startTime = startTime;
        this.endTime = endTime;
        this.slotDurationMinutes = slotDurationMinutes;
        this.pauseMinutes = pauseMinutes;
        this.hasBreak = false; // Valor por defecto
        this.breakStartTime = LocalTime.of(13, 0); // Valor por defecto
        this.breakEndTime = LocalTime.of(14, 0); // Valor por defecto
    }
}
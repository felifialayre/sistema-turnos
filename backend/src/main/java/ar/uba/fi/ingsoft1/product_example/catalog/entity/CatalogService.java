package ar.uba.fi.ingsoft1.product_example.catalog.entity;

import jakarta.persistence.*;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfig;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "catalog_services")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CatalogService {

    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false)
    private Integer durationMinutes;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private Boolean active;

    @Column(nullable = false, columnDefinition = "boolean not null default false")
    private Boolean depositRequired = false;

    @Column(precision = 5, scale = 2)
    private BigDecimal depositPercentage;

    @Column
    private Boolean depositRefundable;

    @Column
    private Integer cancellationWindowHours;

    @OneToMany(mappedBy = "catalogService", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ScheduleConfig> schedules = new ArrayList<>();

    public CatalogService(String name, Integer durationMinutes, BigDecimal price, User user) {
        this.name = name;
        this.durationMinutes = durationMinutes;
        this.price = price;
        this.user = user;
        this.active = true;
        this.depositRequired = false;
        this.schedules = new ArrayList<>();
    }

    public CatalogService(Long id, User user, String name, Integer durationMinutes, BigDecimal price, Boolean active) {
        this.id = id;
        this.user = user;
        this.name = name;
        this.durationMinutes = durationMinutes;
        this.price = price;
        this.active = active;
        this.depositRequired = false;
        this.schedules = new ArrayList<>();
    }
}
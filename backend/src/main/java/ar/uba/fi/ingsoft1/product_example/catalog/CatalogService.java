package ar.uba.fi.ingsoft1.product_example.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import ar.uba.fi.ingsoft1.product_example.user.User;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.persistence.CascadeType;
import jakarta.persistence.OneToMany;
import java.util.List;
import java.util.ArrayList;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfig;
import java.math.BigDecimal;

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
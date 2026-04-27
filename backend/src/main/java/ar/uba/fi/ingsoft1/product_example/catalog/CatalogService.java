package ar.uba.fi.ingsoft1.product_example.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import ar.uba.fi.ingsoft1.product_example.user.User;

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

    @ManyToOne // Muchos servicios para un solo usuario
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

    public CatalogService(String name, Integer durationMinutes, BigDecimal price, User user) {
        this.name = name;
        this.durationMinutes = durationMinutes;
        this.price = price;
        this.user = user;
        this.active = true;
    }
}

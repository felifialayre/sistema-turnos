package ar.uba.fi.ingsoft1.product_example.appointment;

import java.time.LocalDate;
import java.time.LocalDateTime;

import ar.uba.fi.ingsoft1.product_example.employee.Employee;
import ar.uba.fi.ingsoft1.product_example.user.User; // <--- AGREGADO
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(
    name = "blocked_days",
    uniqueConstraints = @UniqueConstraint(columnNames = {"provider_id", "date", "employee_id"}) // <--- ACTUALIZADO
)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BlockedDay {

    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "provider_id", nullable = false)
    private User provider;

    @ManyToOne(fetch = FetchType.LAZY) // <--- AGREGADO
    @JoinColumn(name = "employee_id", nullable = true) 
    private Employee employee;

    @Column(nullable = false)
    private LocalDate date;

    @Column(length = 300)
    private String reason;

    @Column(nullable = false)
    private LocalDateTime blockedAt;

    public BlockedDay(User provider, LocalDate date, String reason, Employee employee) {
        this.provider = provider;
        this.date = date;
        this.reason = reason;
        this.employee = employee;
        this.blockedAt = LocalDateTime.now();
    }
}
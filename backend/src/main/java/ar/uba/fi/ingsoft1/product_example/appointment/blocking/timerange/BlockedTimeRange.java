package ar.uba.fi.ingsoft1.product_example.appointment.blocking.timerange;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "blocked_time_ranges")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BlockedTimeRange {

    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "provider_id", nullable = false)
    private User provider;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = true)
    private Employee employee;

    @Column(nullable = false)
    private LocalDate date;

    @Column(nullable = false)
    private LocalTime startTime;

    @Column(nullable = false)
    private LocalTime endTime;

    @Column(length = 300)
    private String reason;

    @Column(nullable = false)
    private LocalDateTime blockedAt;

    public BlockedTimeRange(User provider, Employee employee, LocalDate date,
                            LocalTime startTime, LocalTime endTime, String reason) {
        this.provider = provider;
        this.employee = employee;
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
        this.reason = reason;
        this.blockedAt = LocalDateTime.now();
    }
}

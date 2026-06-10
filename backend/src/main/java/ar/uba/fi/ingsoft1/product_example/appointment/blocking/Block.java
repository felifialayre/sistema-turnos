package ar.uba.fi.ingsoft1.product_example.appointment.blocking;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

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
@Table(name = "blocks")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Block {

    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "provider_id", nullable = false)
    private User provider;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id")
    private Employee employee;

    @Column(nullable = false)
    private LocalDate date;

    private LocalTime startTime;

    private LocalTime endTime;

    @Column(length = 300)
    private String reason;

    @Column(nullable = false)
    private LocalDateTime blockedAt;

    public Block(User provider, Employee employee, LocalDate date,
                 LocalTime startTime, LocalTime endTime, String reason) {
        this.provider = provider;
        this.employee = employee;
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
        this.reason = reason;
        this.blockedAt = LocalDateTime.now();
    }

    public boolean isFullDay() {
        return startTime == null;
    }

    public boolean overlaps(LocalTime slotStart, LocalTime slotEnd) {
        if (isFullDay()) {
            return true;
        }
        return startTime.isBefore(slotEnd) && endTime.isAfter(slotStart);
    }

    public static List<Block> applicablePartial(List<Block> blocks, Employee employee) {
        return blocks.stream()
                .filter(b -> !b.isFullDay())
                .filter(b -> b.getEmployee() == null
                        || (employee != null && b.getEmployee().getId().equals(employee.getId())))
                .toList();
    }
}

package ar.uba.fi.ingsoft1.product_example.employee.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalTime;

@Entity
@Table(name = "employee_availability_configs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EmployeeAvailabilityConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "employee_availability_configs_seq")
    @SequenceGenerator(name = "employee_availability_configs_seq", sequenceName = "employee_availability_configs_seq", allocationSize = 50)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(nullable = false)
    private Integer dayOfWeek;

    @Column(nullable = false)
    private Boolean active;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "has_break")
    private Boolean hasBreak;

    @Column(name = "break_start_time")
    private LocalTime breakStartTime;

    @Column(name = "break_end_time")
    private LocalTime breakEndTime;

    public boolean overlapsBreak(LocalTime slotStart, int durationMinutes) {
        if (!Boolean.TRUE.equals(hasBreak) || breakStartTime == null || breakEndTime == null) {
            return false;
        }
        LocalTime slotEnd = slotStart.plusMinutes(durationMinutes);
        return slotStart.isBefore(breakEndTime) && slotEnd.isAfter(breakStartTime);
    }
}
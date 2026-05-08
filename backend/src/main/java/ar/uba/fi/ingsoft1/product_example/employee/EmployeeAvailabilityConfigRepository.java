package ar.uba.fi.ingsoft1.product_example.employee;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EmployeeAvailabilityConfigRepository extends JpaRepository<EmployeeAvailabilityConfig, Long> {

    List<EmployeeAvailabilityConfig> findByEmployeeOrderByDayOfWeekAsc(Employee employee);
}

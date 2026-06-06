package ar.uba.fi.ingsoft1.product_example.employee.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeAvailabilityConfigRepository;
import ar.uba.fi.ingsoft1.product_example.employee.entity.EmployeeAvailabilityConfig;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;

import java.util.List;

public interface EmployeeAvailabilityConfigRepository extends JpaRepository<EmployeeAvailabilityConfig, Long> {

    List<EmployeeAvailabilityConfig> findByEmployeeOrderByDayOfWeekAsc(Employee employee);
}

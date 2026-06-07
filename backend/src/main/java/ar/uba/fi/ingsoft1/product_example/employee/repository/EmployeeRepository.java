package ar.uba.fi.ingsoft1.product_example.employee.repository;

import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.employee.entity.EmployeeAvailabilityConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    List<Employee> findByUserAndDeletedFalse(User user);

    List<Employee> findByUserAndActiveAndDeletedFalse(User user, Boolean active);

    Optional<Employee> findByIdAndUserAndDeletedFalse(Long id, User user);

    Optional<Employee> findFirstByUserAndProviderProfileTrueOrderByIdAsc(User user);
}

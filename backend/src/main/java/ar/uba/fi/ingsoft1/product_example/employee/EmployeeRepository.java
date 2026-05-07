package ar.uba.fi.ingsoft1.product_example.employee;

import ar.uba.fi.ingsoft1.product_example.user.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    List<Employee> findByUser(User user);

    List<Employee> findByUserAndActive(User user, Boolean active);

    Optional<Employee> findByIdAndUser(Long id, User user);
}

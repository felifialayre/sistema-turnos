package ar.uba.fi.ingsoft1.product_example.appointment.blocking;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;

public interface BlockRepository extends JpaRepository<Block, Long> {

    List<Block> findByProviderAndDate(User provider, LocalDate date);

    List<Block> findByProviderAndDateBetween(User provider, LocalDate from, LocalDate to);

    boolean existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(User provider, LocalDate date);

    boolean existsByProviderAndDateAndStartTimeIsNullAndEmployee(User provider, LocalDate date, Employee employee);

    Optional<Block> findByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(User provider, LocalDate date);

    Optional<Block> findByProviderAndDateAndStartTimeIsNullAndEmployee(User provider, LocalDate date, Employee employee);
}

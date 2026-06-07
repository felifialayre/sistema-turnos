package ar.uba.fi.ingsoft1.product_example.appointment.blocking.day;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;

public interface BlockedDayRepository extends JpaRepository<BlockedDay, Long> {

    boolean existsByProviderAndDate(User provider, LocalDate date);

    boolean existsByProviderAndDateAndEmployeeIsNull(User provider, LocalDate date);

    boolean existsByProviderAndDateAndEmployee(User provider, LocalDate date, Employee employee);

    Optional<BlockedDay> findByProviderAndDate(User provider, LocalDate date);

    Optional<BlockedDay> findByProviderAndDateAndEmployeeIsNull(User provider, LocalDate date);

    Optional<BlockedDay> findByProviderAndDateAndEmployee(User provider, LocalDate date, Employee employee);

    List<BlockedDay> findByProviderAndDateBetween(User provider, LocalDate from, LocalDate to);
}
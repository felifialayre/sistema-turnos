package ar.uba.fi.ingsoft1.product_example.appointment;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import ar.uba.fi.ingsoft1.product_example.user.User;

public interface BlockedDayRepository extends JpaRepository<BlockedDay, Long> {

    boolean existsByProviderAndDate(User provider, LocalDate date);

    Optional<BlockedDay> findByProviderAndDate(User provider, LocalDate date);

    List<BlockedDay> findByProviderAndDateBetween(User provider, LocalDate from, LocalDate to);
}
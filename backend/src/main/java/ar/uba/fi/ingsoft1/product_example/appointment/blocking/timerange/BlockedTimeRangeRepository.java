package ar.uba.fi.ingsoft1.product_example.appointment.blocking.timerange;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import ar.uba.fi.ingsoft1.product_example.user.entity.User;

public interface BlockedTimeRangeRepository extends JpaRepository<BlockedTimeRange, Long> {

    List<BlockedTimeRange> findByProviderAndDate(User provider, LocalDate date);

    List<BlockedTimeRange> findByProviderAndDateBetween(User provider, LocalDate from, LocalDate to);
}

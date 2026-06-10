package ar.uba.fi.ingsoft1.product_example.appointment.booking;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import ar.uba.fi.ingsoft1.product_example.user.entity.User;

public interface SlotHoldRepository extends JpaRepository<SlotHold, Long> {

    Optional<SlotHold> findByToken(String token);

    List<SlotHold> findByProviderAndDateAndExpiresAtAfter(User provider, LocalDate date, LocalDateTime now);

    void deleteByExpiresAtBefore(LocalDateTime now);
}

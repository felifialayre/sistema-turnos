package ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter;

import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ClientCancellationCounterRepository extends JpaRepository<ClientCancellationCounter, Long> {

    Optional<ClientCancellationCounter> findByProviderAndClientEmail(User provider, String clientEmail);
}

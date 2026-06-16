package ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import ar.uba.fi.ingsoft1.product_example.appointment.CancellationActor;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ClientCancellationCounterService {

    private final ClientCancellationCounterRepository counterRepository;

    @Transactional(propagation = Propagation.REQUIRED)
    public void increment(User provider, String clientEmail, CancellationActor cancelledBy) {
        if (clientEmail == null || clientEmail.isBlank()) return;

        String normalizedEmail = clientEmail.toLowerCase().trim();

        ClientCancellationCounter counter = counterRepository
                .findByProviderAndClientEmail(provider, normalizedEmail)
                .orElseGet(() -> new ClientCancellationCounter(provider, normalizedEmail));

        counter.increment(cancelledBy);
        counterRepository.save(counter);
    }
}

package ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.uba.fi.ingsoft1.product_example.appointment.CancellationActor;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;

@ExtendWith(MockitoExtension.class)
class ClientCancellationCounterServiceTest {

    @Mock
    private ClientCancellationCounterRepository counterRepository;

    @InjectMocks
    private ClientCancellationCounterService service;

    private User provider;

    @BeforeEach
    void setUp() {
        provider = new User();
        provider.setId(1L);
        provider.setUsername("prestador@test.com");
    }

    @Test
    void increment_createsCounterWhenNoneExists() {
        when(counterRepository.findByProviderAndClientEmail(provider, "juan@test.com"))
                .thenReturn(Optional.empty());

        service.increment(provider, "juan@test.com", CancellationActor.CLIENT);

        ArgumentCaptor<ClientCancellationCounter> captor =
                ArgumentCaptor.forClass(ClientCancellationCounter.class);
        verify(counterRepository).save(captor.capture());
        ClientCancellationCounter saved = captor.getValue();
        assertEquals(1, saved.getByClient());
        assertEquals(0, saved.getByProvider());
        assertEquals("juan@test.com", saved.getClientEmail());
    }

    @Test
    void increment_updatesExistingCounterByClient() {
        ClientCancellationCounter existing = new ClientCancellationCounter(provider, "juan@test.com");
        existing.setByClient(3);
        existing.setByProvider(1);
        when(counterRepository.findByProviderAndClientEmail(provider, "juan@test.com"))
                .thenReturn(Optional.of(existing));

        service.increment(provider, "juan@test.com", CancellationActor.CLIENT);

        assertEquals(4, existing.getByClient());
        assertEquals(1, existing.getByProvider());
        verify(counterRepository).save(existing);
    }

    @Test
    void increment_updatesExistingCounterByProvider() {
        ClientCancellationCounter existing = new ClientCancellationCounter(provider, "juan@test.com");
        existing.setByClient(2);
        existing.setByProvider(2);
        when(counterRepository.findByProviderAndClientEmail(provider, "juan@test.com"))
                .thenReturn(Optional.of(existing));

        service.increment(provider, "juan@test.com", CancellationActor.PROVIDER);

        assertEquals(2, existing.getByClient());
        assertEquals(3, existing.getByProvider());
    }

    @Test
    void increment_nullEmail_isNoOp() {
        service.increment(provider, null, CancellationActor.CLIENT);

        verify(counterRepository, never()).findByProviderAndClientEmail(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
        verify(counterRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void increment_blankEmail_isNoOp() {
        service.increment(provider, "   ", CancellationActor.CLIENT);

        verify(counterRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void increment_normalizesEmailLowercaseAndTrim() {
        when(counterRepository.findByProviderAndClientEmail(provider, "juan@test.com"))
                .thenReturn(Optional.empty());

        service.increment(provider, "  JUAN@TEST.COM  ", CancellationActor.CLIENT);

        verify(counterRepository).findByProviderAndClientEmail(provider, "juan@test.com");
        ArgumentCaptor<ClientCancellationCounter> captor =
                ArgumentCaptor.forClass(ClientCancellationCounter.class);
        verify(counterRepository).save(captor.capture());
        assertEquals("juan@test.com", captor.getValue().getClientEmail());
    }

    @Test
    void increment_unknownCancelledBy_treatedAsProvider() {
        // El service incrementa byClient solo cuando es "CLIENT"; cualquier otro valor
        // (incluido SYSTEM o un valor inesperado) cae en byProvider.
        ClientCancellationCounter existing = new ClientCancellationCounter(provider, "juan@test.com");
        when(counterRepository.findByProviderAndClientEmail(provider, "juan@test.com"))
                .thenReturn(Optional.of(existing));

        service.increment(provider, "juan@test.com", CancellationActor.SYSTEM);

        assertEquals(0, existing.getByClient());
        assertEquals(1, existing.getByProvider());
    }
}

package ar.uba.fi.ingsoft1.product_example.client.service;

import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.CancellationActor;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.ClientCancellationCounter;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.ClientCancellationCounterRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.ClientCancellationHistoryDTO;
import ar.uba.fi.ingsoft1.product_example.client.mapper.ClientSummaryMapper;
import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class ClientHistoryServiceTest {

    @Mock
    private AppointmentRepository appointmentRepository;

    @Mock
    private ClientCancellationCounterRepository counterRepository;

    @Mock
    private CurrentUserResolver currentUserResolver;

    @Spy
    private ClientSummaryMapper clientSummaryMapper;

    @InjectMocks
    private ClientHistoryService clientHistoryService;

    private User mockProvider;

    @BeforeEach
    void setUp() {
        mockProvider = new User();
        mockProvider.setId(1L);
        mockProvider.setUsername("prestador@test.com");

        lenient().when(currentUserResolver.getCurrentUser()).thenReturn(mockProvider);
    }

    private Appointment appointment(String name, String lastName, String email, String phone,
                                    LocalDate date, boolean cancelled) {
        Appointment a = new Appointment();
        a.setProvider(mockProvider);
        a.setClientName(name);
        a.setClientLastName(lastName);
        a.setClientEmail(email);
        a.setClientPhone(phone);
        a.setDate(date);
        a.setStartTime(LocalTime.of(10, 0));
        a.setCancelled(cancelled);
        return a;
    }

    @Test
    void cancellationHistoryByEmailOnlyIncludesAppointmentsOfTheLoggedProvider() {
        User otroProvider = new User();
        otroProvider.setId(2L);
        otroProvider.setUsername("otro@test.com");

        Appointment cancelMia = appointment("Juan", "Pérez", "juan@test.com", "111",
                LocalDate.now().minusDays(2), true);
        cancelMia.setId(10L);
        cancelMia.setProvider(mockProvider);
        cancelMia.setCancelledBy(CancellationActor.CLIENT);

        when(appointmentRepository.findCancellationsByClientEmailAndProvider("juan@test.com", mockProvider))
                .thenReturn(List.of(cancelMia));
        when(counterRepository.findByProviderAndClientEmail(mockProvider, "juan@test.com"))
                .thenReturn(Optional.empty());

        ClientCancellationHistoryDTO history = clientHistoryService.getCancellationHistory("email:juan@test.com");

        assertEquals(1, history.cancellations().size());
        assertEquals(10L, history.cancellations().get(0).appointmentId());
    }

    @Test
    void cancellationHistoryByEmail_usesCounterValuesWhenPresent() {
        Appointment c1 = appointment("Ana", "G", "ana@test.com", "1", LocalDate.now().minusDays(3), true);
        c1.setCancelledBy(CancellationActor.CLIENT);

        ClientCancellationCounter counter = new ClientCancellationCounter(mockProvider, "ana@test.com");
        counter.setByClient(7);
        counter.setByProvider(2);

        when(appointmentRepository.findCancellationsByClientEmailAndProvider("ana@test.com", mockProvider))
                .thenReturn(List.of(c1));
        when(counterRepository.findByProviderAndClientEmail(mockProvider, "ana@test.com"))
                .thenReturn(Optional.of(counter));

        ClientCancellationHistoryDTO history = clientHistoryService.getCancellationHistory("ana@test.com");

        assertEquals(7, history.byClient());
        assertEquals(2, history.byProvider());
        assertEquals(9, history.total());
        assertEquals(1, history.cancellations().size());
    }

    @Test
    void cancellationHistoryByEmail_fallsBackToListCountWhenCounterAbsent() {
        Appointment porCliente = appointment("Ana", "G", "ana@test.com", "1",
                LocalDate.now().minusDays(3), true);
        porCliente.setCancelledBy(CancellationActor.CLIENT);
        Appointment porPrestador = appointment("Ana", "G", "ana@test.com", "1",
                LocalDate.now().minusDays(2), true);
        porPrestador.setCancelledBy(CancellationActor.PROVIDER);

        when(appointmentRepository.findCancellationsByClientEmailAndProvider("ana@test.com", mockProvider))
                .thenReturn(List.of(porCliente, porPrestador));
        when(counterRepository.findByProviderAndClientEmail(mockProvider, "ana@test.com"))
                .thenReturn(Optional.empty());

        ClientCancellationHistoryDTO history = clientHistoryService.getCancellationHistory("ana@test.com");

        assertEquals(1, history.byClient());
        assertEquals(1, history.byProvider());
        assertEquals(2, history.total());
    }

    @Test
    void cancellationHistoryForAnonymousClient_filtersByProviderAndCancelledOnly() {
        Appointment walkInCancel = appointment("Carlos", "Ruiz", null, "555",
                LocalDate.now().minusDays(2), true);
        walkInCancel.setId(20L);
        walkInCancel.setCancelledBy(CancellationActor.PROVIDER);

        Appointment walkInVisita = appointment("Carlos", "Ruiz", null, "555",
                LocalDate.now().minusDays(5), false);
        walkInVisita.setId(21L);

        Appointment otroWalkIn = appointment("Otro", "Cliente", null, "999",
                LocalDate.now().minusDays(1), true);
        otroWalkIn.setId(22L);
        otroWalkIn.setCancelledBy(CancellationActor.CLIENT);

        when(appointmentRepository.findByProvider(mockProvider))
                .thenReturn(List.of(walkInCancel, walkInVisita, otroWalkIn));

        ClientCancellationHistoryDTO history =
                clientHistoryService.getCancellationHistory("anon:carlos ruiz|555");

        assertEquals(1, history.cancellations().size());
        assertEquals(20L, history.cancellations().get(0).appointmentId());
        assertEquals(1, history.byProvider());
        assertEquals(0, history.byClient());
    }

    @Test
    void cancellationHistory_assignsSYSTEMWhenCancelledByIsNull() {
        Appointment cancelLegacy = appointment("Ana", "G", "ana@test.com", "1",
                LocalDate.now().minusDays(2), true);
        cancelLegacy.setCancelledBy(null);

        when(appointmentRepository.findCancellationsByClientEmailAndProvider("ana@test.com", mockProvider))
                .thenReturn(List.of(cancelLegacy));
        when(counterRepository.findByProviderAndClientEmail(mockProvider, "ana@test.com"))
                .thenReturn(Optional.empty());

        ClientCancellationHistoryDTO history = clientHistoryService.getCancellationHistory("ana@test.com");

        assertEquals(CancellationActor.SYSTEM, history.cancellations().get(0).cancelledBy());
        assertEquals(0, history.byClient());
        assertEquals(0, history.byProvider());
    }

    @Test
    void cancellationHistory_normalizesEmailCaseAndTrim() {
        Appointment c1 = appointment("Ana", "G", "ana@test.com", "1",
                LocalDate.now().minusDays(2), true);
        c1.setCancelledBy(CancellationActor.CLIENT);

        when(appointmentRepository.findCancellationsByClientEmailAndProvider("ana@test.com", mockProvider))
                .thenReturn(List.of(c1));
        when(counterRepository.findByProviderAndClientEmail(mockProvider, "ana@test.com"))
                .thenReturn(Optional.empty());

        ClientCancellationHistoryDTO history =
                clientHistoryService.getCancellationHistory("email:  ANA@TEST.COM  ");

        assertEquals(1, history.cancellations().size());
    }

    @Test
    void cancellationHistory_emptyResult_returnsZeroCountsAndEmptyName() {
        when(appointmentRepository.findCancellationsByClientEmailAndProvider("nadie@test.com", mockProvider))
                .thenReturn(List.of());
        when(counterRepository.findByProviderAndClientEmail(mockProvider, "nadie@test.com"))
                .thenReturn(Optional.empty());

        ClientCancellationHistoryDTO history = clientHistoryService.getCancellationHistory("nadie@test.com");

        assertEquals(0, history.total());
        assertEquals(0, history.byClient());
        assertEquals(0, history.byProvider());
        assertEquals("", history.clientName());
        assertTrue(history.cancellations().isEmpty());
    }
}
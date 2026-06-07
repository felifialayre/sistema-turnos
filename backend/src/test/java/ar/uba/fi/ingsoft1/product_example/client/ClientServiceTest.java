package ar.uba.fi.ingsoft1.product_example.client;
import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.ClientCancellationCounter;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.ClientCancellationCounterRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.ClientCancellationHistoryDTO;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.client.ClientSearchDTO;
import ar.uba.fi.ingsoft1.product_example.shared.PageResponse;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.repository.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;

@ExtendWith(MockitoExtension.class)
public class ClientServiceTest {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Mock
    private AppointmentRepository appointmentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ClientCancellationCounterRepository counterRepository;

    @InjectMocks
    private ClientService clientService;

    private User mockProvider;

    @BeforeEach
    void setUp() {
        mockProvider = new User();
        mockProvider.setId(1L);
        mockProvider.setUsername("prestador@test.com");

        JwtUserDetails jwtUser = new JwtUserDetails("prestador@test.com", UserRole.ADMIN, "Peluquería", "Prestador de prueba");
        Authentication authentication = mock(Authentication.class);
        lenient().when(authentication.getPrincipal()).thenReturn(jwtUser);
        SecurityContext securityContext = mock(SecurityContext.class);
        lenient().when(securityContext.getAuthentication()).thenReturn(authentication);
        SecurityContextHolder.setContext(securityContext);

        lenient().when(userRepository.findByUsername("prestador@test.com")).thenReturn(Optional.of(mockProvider));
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
    void groupsAppointmentsByEmailAndCountsOnlyRealVisits() {
        LocalDate juanFirst = LocalDate.now().minusDays(10);
        LocalDate juanLast = LocalDate.now().minusDays(3);
        LocalDate juanCancelled = LocalDate.now().minusDays(5);
        LocalDate anaVisit = LocalDate.now().minusDays(7);

        when(appointmentRepository.findByProvider(mockProvider)).thenReturn(List.of(
                appointment("Juan", "Pérez", "juan@test.com", "111", juanFirst, false),
                appointment("Juan", "Pérez", "juan@test.com", "111", juanLast, false),
                appointment("Juan", "Pérez", "juan@test.com", "111", juanCancelled, true),
                appointment("Ana", "Gómez", "ana@test.com", "222", anaVisit, false)
        ));

        PageResponse<ClientSummaryDTO> response = clientService.getClients(new ClientSearchDTO(0, 1000, Optional.empty()));
        List<ClientSummaryDTO> clients = response.content();

        assertEquals(2, clients.size());

        // Ordenados por última visita, más reciente primero: Juan (-3) antes que Ana (-7).
        ClientSummaryDTO juan = clients.get(0);
        assertEquals("Juan Pérez", juan.name());
        assertEquals("juan@test.com", juan.email());
        assertEquals("111", juan.phone());
        assertEquals(2, juan.visits()); // el turno cancelado no cuenta
        assertEquals(juanLast.format(DATE_FORMAT), juan.lastVisit());

        ClientSummaryDTO ana = clients.get(1);
        assertEquals("Ana Gómez", ana.name());
        assertEquals("ana@test.com", ana.email());
        assertEquals(1, ana.visits());
        assertEquals(anaVisit.format(DATE_FORMAT), ana.lastVisit());
    }

    @Test
    void includesWalkInsWithoutEmailGroupedByNameAndPhone() {
        LocalDate first = LocalDate.now().minusDays(8);
        LocalDate second = LocalDate.now().minusDays(2);

        when(appointmentRepository.findByProvider(mockProvider)).thenReturn(List.of(
                appointment("Carlos", "Ruiz", null, "555", first, false),
                appointment("Carlos", "Ruiz", null, "555", second, false)
        ));

        PageResponse<ClientSummaryDTO> response = clientService.getClients(new ClientSearchDTO(0, 1000, Optional.empty()));
        List<ClientSummaryDTO> clients = response.content();

        assertEquals(1, clients.size()); // las dos reservas son el mismo walk-in
        ClientSummaryDTO carlos = clients.get(0);
        assertEquals("Carlos Ruiz", carlos.name());
        assertEquals("", carlos.email());
        assertEquals("555", carlos.phone());
        assertEquals(2, carlos.visits());
        assertEquals(second.format(DATE_FORMAT), carlos.lastVisit());
    }

    @Test
    void clientWithOnlyFutureAppointmentsIsNotListed() {
        LocalDate future = LocalDate.now().plusDays(5);

        when(appointmentRepository.findByProvider(mockProvider)).thenReturn(List.of(
                appointment("Lucía", "Díaz", "lucia@test.com", "777", future, false)
        ));

        PageResponse<ClientSummaryDTO> response = clientService.getClients(new ClientSearchDTO(0, 1000, Optional.empty()));
        List<ClientSummaryDTO> clients = response.content();

        // Todavía no visitó (0 visitas reales) => no aparece en la lista.
        assertTrue(clients.isEmpty());
    }

    @Test
    void clientWithOnlyCancelledPastAppointmentsIsNotListed() {
        LocalDate pastCancelled = LocalDate.now().minusDays(4);

        when(appointmentRepository.findByProvider(mockProvider)).thenReturn(List.of(
                appointment("Pedro", "López", "pedro@test.com", "888", pastCancelled, true)
        ));

        PageResponse<ClientSummaryDTO> response = clientService.getClients(new ClientSearchDTO(0, 1000, Optional.empty()));
        List<ClientSummaryDTO> clients = response.content();

        // Su único turno pasado fue cancelado => 0 visitas => no aparece.
        assertTrue(clients.isEmpty());
    }

    @Test
    void clientWithPastVisitAndFutureBookingIsListedCountingOnlyTheVisit() {
        LocalDate pastVisit = LocalDate.now().minusDays(6);
        LocalDate future = LocalDate.now().plusDays(3);

        when(appointmentRepository.findByProvider(mockProvider)).thenReturn(List.of(
                appointment("Sofía", "Mar", "sofia@test.com", "999", pastVisit, false),
                appointment("Sofía", "Mar", "sofia@test.com", "999", future, false)
        ));

        PageResponse<ClientSummaryDTO> response = clientService.getClients(new ClientSearchDTO(0, 1000, Optional.empty()));
        List<ClientSummaryDTO> clients = response.content();

        assertEquals(1, clients.size());
        ClientSummaryDTO sofia = clients.get(0);
        assertEquals(1, sofia.visits()); // el turno futuro no cuenta como visita
        assertEquals(pastVisit.format(DATE_FORMAT), sofia.lastVisit()); // última = la visita pasada, no el turno futuro
    }

    @Test
    void queriesAppointmentsScopedToCurrentProvider() {
        when(appointmentRepository.findByProvider(mockProvider)).thenReturn(List.of());

        clientService.getClients(new ClientSearchDTO(0, 1000, Optional.empty()));

        // El listado se arma solo con los turnos del prestador logueado, no con todos.
        verify(appointmentRepository).findByProvider(mockProvider);
    }

    @Test
    void walkInsWithSameNameButDifferentPhoneAreSeparateClients() {
        LocalDate past = LocalDate.now().minusDays(2);
        when(appointmentRepository.findByProvider(mockProvider)).thenReturn(List.of(
                appointment("Carlos", "Ruiz", null, "111", past, false),
                appointment("Carlos", "Ruiz", null, "222", past, false)
        ));

        PageResponse<ClientSummaryDTO> response = clientService.getClients(new ClientSearchDTO(0, 1000, Optional.empty()));
        List<ClientSummaryDTO> clients = response.content();
        assertEquals(2, clients.size());
    }

    @Test
    void clientsAreOrderedByMostRecentVisitFirst() {
        LocalDate d1 = LocalDate.now().minusDays(10);
        LocalDate d2 = LocalDate.now().minusDays(5);
        LocalDate d3 = LocalDate.now().minusDays(1);

        when(appointmentRepository.findByProvider(mockProvider)).thenReturn(List.of(
                appointment("A", "A", "a@t.com", "1", d1, false),
                appointment("B", "B", "b@t.com", "2", d2, false),
                appointment("C", "C", "c@t.com", "3", d3, false)
        ));

        PageResponse<ClientSummaryDTO> response = clientService.getClients(new ClientSearchDTO(0, 1000, Optional.empty()));
        List<ClientSummaryDTO> clients = response.content();
        assertEquals("C C", clients.get(0).name());
        assertEquals("B B", clients.get(1).name());
        assertEquals("A A", clients.get(2).name());
    }

    @Test
    void providerWithoutAppointmentsReturnsEmptyList() {
        when(appointmentRepository.findByProvider(mockProvider)).thenReturn(List.of());
        assertTrue(clientService.getClients(new ClientSearchDTO(0, 1000, Optional.empty())).content().isEmpty());
    }

    @Test
    void emailsWithDifferentCasingAreGroupedAsSameClient() {
        LocalDate past = LocalDate.now().minusDays(3);
        when(appointmentRepository.findByProvider(mockProvider)).thenReturn(List.of(
                appointment("Juan", "P", "juan@test.com", "111", past, false),
                appointment("Juan", "P", "JUAN@TEST.COM", "111", past, false)
        ));

        PageResponse<ClientSummaryDTO> response = clientService.getClients(new ClientSearchDTO(0, 1000, Optional.empty()));
        List<ClientSummaryDTO> clients = response.content();
        assertEquals(1, clients.size());
        assertEquals(2, clients.get(0).visits());
    }

    @Test
    void lastVisitIsMostRecentPastDateIgnoringFuture() {
        LocalDate p10 = LocalDate.now().minusDays(10);
        LocalDate p3  = LocalDate.now().minusDays(3);
        LocalDate f5  = LocalDate.now().plusDays(5);

        when(appointmentRepository.findByProvider(mockProvider)).thenReturn(List.of(
                appointment("Ana", "G", "ana@test.com", "1", p10, false),
                appointment("Ana", "G", "ana@test.com", "1", p3,  false),
                appointment("Ana", "G", "ana@test.com", "1", f5,  false)
        ));

        PageResponse<ClientSummaryDTO> response = clientService.getClients(new ClientSearchDTO(0, 1000, Optional.empty()));
        List<ClientSummaryDTO> clients = response.content();
        assertEquals(1, clients.size());
        assertEquals(p3.format(DATE_FORMAT), clients.get(0).lastVisit());
        assertEquals(2, clients.get(0).visits());
    }

    @Test
    void userNotFoundInRepositoryReturns401() {
        when(userRepository.findByUsername("prestador@test.com")).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> clientService.getClients(new ClientSearchDTO(0, 1000, Optional.empty())));
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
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
        cancelMia.setCancelledBy("CLIENT");

        Appointment cancelDeOtro = appointment("Juan", "Pérez", "juan@test.com", "111",
                LocalDate.now().minusDays(1), true);
        cancelDeOtro.setId(11L);
        cancelDeOtro.setProvider(otroProvider);
        cancelDeOtro.setCancelledBy("CLIENT");

        // La query ya scopea por prestador: solo cancelMia es del provider logueado.
        // cancelDeOtro queda fuera porque pertenece a otro provider.
        when(appointmentRepository.findCancellationsByClientEmailAndProvider("juan@test.com", mockProvider))
                .thenReturn(List.of(cancelMia));
        when(counterRepository.findByProviderAndClientEmail(mockProvider, "juan@test.com"))
                .thenReturn(Optional.empty());

        ClientCancellationHistoryDTO history = clientService.getCancellationHistory("email:juan@test.com");

        assertEquals(1, history.cancellations().size());
        assertEquals(10L, history.cancellations().get(0).appointmentId());
    }

    @Test
    void cancellationHistoryByEmail_usesCounterValuesWhenPresent() {
        // El counter es la fuente de verdad de los totales históricos:
        // incluye cancelaciones cuyos appointments ya pueden haber sido purgados.
        Appointment c1 = appointment("Ana", "G", "ana@test.com", "1", LocalDate.now().minusDays(3), true);
        c1.setCancelledBy("CLIENT");

        ClientCancellationCounter counter = new ClientCancellationCounter(mockProvider, "ana@test.com");
        counter.setByClient(7);
        counter.setByProvider(2);

        when(appointmentRepository.findCancellationsByClientEmailAndProvider("ana@test.com", mockProvider))
                .thenReturn(List.of(c1));
        when(counterRepository.findByProviderAndClientEmail(mockProvider, "ana@test.com"))
                .thenReturn(Optional.of(counter));

        ClientCancellationHistoryDTO history = clientService.getCancellationHistory("ana@test.com");

        assertEquals(7, history.byClient());
        assertEquals(2, history.byProvider());
        assertEquals(9, history.total());
        // La lista sigue siendo la del repo (un solo appointment), no el conteo del counter.
        assertEquals(1, history.cancellations().size());
    }

    @Test
    void cancellationHistoryByEmail_fallsBackToListCountWhenCounterAbsent() {
        Appointment porCliente = appointment("Ana", "G", "ana@test.com", "1",
                LocalDate.now().minusDays(3), true);
        porCliente.setCancelledBy("CLIENT");
        Appointment porPrestador = appointment("Ana", "G", "ana@test.com", "1",
                LocalDate.now().minusDays(2), true);
        porPrestador.setCancelledBy("PROVIDER");

        when(appointmentRepository.findCancellationsByClientEmailAndProvider("ana@test.com", mockProvider))
                .thenReturn(List.of(porCliente, porPrestador));
        when(counterRepository.findByProviderAndClientEmail(mockProvider, "ana@test.com"))
                .thenReturn(Optional.empty());

        ClientCancellationHistoryDTO history = clientService.getCancellationHistory("ana@test.com");

        assertEquals(1, history.byClient());
        assertEquals(1, history.byProvider());
        assertEquals(2, history.total());
    }

    @Test
    void cancellationHistoryForAnonymousClient_filtersByProviderAndCancelledOnly() {
        // Walk-in sin email: la rama anónima usa findByProvider + filtra por groupingKey.
        Appointment walkInCancel = appointment("Carlos", "Ruiz", null, "555",
                LocalDate.now().minusDays(2), true);
        walkInCancel.setId(20L);
        walkInCancel.setCancelledBy("PROVIDER");

        Appointment walkInVisita = appointment("Carlos", "Ruiz", null, "555",
                LocalDate.now().minusDays(5), false);
        walkInVisita.setId(21L);

        Appointment otroWalkIn = appointment("Otro", "Cliente", null, "999",
                LocalDate.now().minusDays(1), true);
        otroWalkIn.setId(22L);
        otroWalkIn.setCancelledBy("CLIENT");

        when(appointmentRepository.findByProvider(mockProvider))
                .thenReturn(List.of(walkInCancel, walkInVisita, otroWalkIn));

        ClientCancellationHistoryDTO history =
                clientService.getCancellationHistory("anon:carlos ruiz|555");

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

        ClientCancellationHistoryDTO history = clientService.getCancellationHistory("ana@test.com");

        assertEquals("SYSTEM", history.cancellations().get(0).cancelledBy());
        assertEquals(0, history.byClient());
        assertEquals(0, history.byProvider());
    }

    @Test
    void cancellationHistory_normalizesEmailCaseAndTrim() {
        Appointment c1 = appointment("Ana", "G", "ana@test.com", "1",
                LocalDate.now().minusDays(2), true);
        c1.setCancelledBy("CLIENT");

        when(appointmentRepository.findCancellationsByClientEmailAndProvider("ana@test.com", mockProvider))
                .thenReturn(List.of(c1));
        when(counterRepository.findByProviderAndClientEmail(mockProvider, "ana@test.com"))
                .thenReturn(Optional.empty());

        // clientId entra con prefijo, espacios y mayúsculas: se normaliza antes de consultar.
        ClientCancellationHistoryDTO history =
                clientService.getCancellationHistory("email:  ANA@TEST.COM  ");

        assertEquals(1, history.cancellations().size());
    }

    @Test
    void cancellationHistory_emptyResult_returnsZeroCountsAndEmptyName() {
        when(appointmentRepository.findCancellationsByClientEmailAndProvider("nadie@test.com", mockProvider))
                .thenReturn(List.of());
        when(counterRepository.findByProviderAndClientEmail(mockProvider, "nadie@test.com"))
                .thenReturn(Optional.empty());

        ClientCancellationHistoryDTO history = clientService.getCancellationHistory("nadie@test.com");

        assertEquals(0, history.total());
        assertEquals(0, history.byClient());
        assertEquals(0, history.byProvider());
        assertEquals("", history.clientName());
        assertTrue(history.cancellations().isEmpty());
    }
}
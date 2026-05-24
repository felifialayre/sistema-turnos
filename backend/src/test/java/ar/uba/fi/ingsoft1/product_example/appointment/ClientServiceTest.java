package ar.uba.fi.ingsoft1.product_example.appointment;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class ClientServiceTest {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Mock
    private AppointmentRepository appointmentRepository;

    @Mock
    private UserRepository userRepository;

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

        List<ClientSummaryDTO> clients = clientService.getClients();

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

        List<ClientSummaryDTO> clients = clientService.getClients();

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

        List<ClientSummaryDTO> clients = clientService.getClients();

        // Todavía no visitó (0 visitas reales) => no aparece en la lista.
        assertTrue(clients.isEmpty());
    }

    @Test
    void clientWithOnlyCancelledPastAppointmentsIsNotListed() {
        LocalDate pastCancelled = LocalDate.now().minusDays(4);

        when(appointmentRepository.findByProvider(mockProvider)).thenReturn(List.of(
                appointment("Pedro", "López", "pedro@test.com", "888", pastCancelled, true)
        ));

        List<ClientSummaryDTO> clients = clientService.getClients();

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

        List<ClientSummaryDTO> clients = clientService.getClients();

        assertEquals(1, clients.size());
        ClientSummaryDTO sofia = clients.get(0);
        assertEquals(1, sofia.visits()); // el turno futuro no cuenta como visita
        assertEquals(pastVisit.format(DATE_FORMAT), sofia.lastVisit()); // última = la visita pasada, no el turno futuro
    }

    @Test
    void queriesAppointmentsScopedToCurrentProvider() {
        when(appointmentRepository.findByProvider(mockProvider)).thenReturn(List.of());

        clientService.getClients();

        // El listado se arma solo con los turnos del prestador logueado, no con todos.
        verify(appointmentRepository).findByProvider(mockProvider);
    }
}

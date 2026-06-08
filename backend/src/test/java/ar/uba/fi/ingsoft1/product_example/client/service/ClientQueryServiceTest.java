package ar.uba.fi.ingsoft1.product_example.client.service;

import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.client.dto.ClientSearchDTO;
import ar.uba.fi.ingsoft1.product_example.client.dto.ClientSummaryDTO;
import ar.uba.fi.ingsoft1.product_example.client.mapper.ClientSummaryMapper;
import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;
import ar.uba.fi.ingsoft1.product_example.shared.PageResponse;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;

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
import org.mockito.Spy;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
public class ClientQueryServiceTest {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Mock
    private AppointmentRepository appointmentRepository;

    @Mock
    private CurrentUserResolver currentUserResolver;

    @Spy
    private ClientSummaryMapper clientSummaryMapper;

    @InjectMocks
    private ClientQueryService clientQueryService;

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

        PageResponse<ClientSummaryDTO> response = clientQueryService.getClients(new ClientSearchDTO(0, 1000, Optional.empty()));
        List<ClientSummaryDTO> clients = response.content();

        assertEquals(2, clients.size());

        ClientSummaryDTO juan = clients.get(0);
        assertEquals("Juan Pérez", juan.name());
        assertEquals("juan@test.com", juan.email());
        assertEquals("111", juan.phone());
        assertEquals(2, juan.visits());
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

        PageResponse<ClientSummaryDTO> response = clientQueryService.getClients(new ClientSearchDTO(0, 1000, Optional.empty()));
        List<ClientSummaryDTO> clients = response.content();

        assertEquals(1, clients.size());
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

        List<ClientSummaryDTO> clients = clientQueryService.getClients(new ClientSearchDTO(0, 1000, Optional.empty())).content();
        assertTrue(clients.isEmpty());
    }

    @Test
    void clientWithOnlyCancelledPastAppointmentsIsNotListed() {
        LocalDate pastCancelled = LocalDate.now().minusDays(4);
        when(appointmentRepository.findByProvider(mockProvider)).thenReturn(List.of(
                appointment("Pedro", "López", "pedro@test.com", "888", pastCancelled, true)
        ));

        List<ClientSummaryDTO> clients = clientQueryService.getClients(new ClientSearchDTO(0, 1000, Optional.empty())).content();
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

        List<ClientSummaryDTO> clients = clientQueryService.getClients(new ClientSearchDTO(0, 1000, Optional.empty())).content();

        assertEquals(1, clients.size());
        ClientSummaryDTO sofia = clients.get(0);
        assertEquals(1, sofia.visits());
        assertEquals(pastVisit.format(DATE_FORMAT), sofia.lastVisit());
    }

    @Test
    void queriesAppointmentsScopedToCurrentProvider() {
        when(appointmentRepository.findByProvider(mockProvider)).thenReturn(List.of());
        clientQueryService.getClients(new ClientSearchDTO(0, 1000, Optional.empty()));
        verify(appointmentRepository).findByProvider(mockProvider);
    }

    @Test
    void walkInsWithSameNameButDifferentPhoneAreSeparateClients() {
        LocalDate past = LocalDate.now().minusDays(2);
        when(appointmentRepository.findByProvider(mockProvider)).thenReturn(List.of(
                appointment("Carlos", "Ruiz", null, "111", past, false),
                appointment("Carlos", "Ruiz", null, "222", past, false)
        ));

        List<ClientSummaryDTO> clients = clientQueryService.getClients(new ClientSearchDTO(0, 1000, Optional.empty())).content();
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

        List<ClientSummaryDTO> clients = clientQueryService.getClients(new ClientSearchDTO(0, 1000, Optional.empty())).content();
        assertEquals("C C", clients.get(0).name());
        assertEquals("B B", clients.get(1).name());
        assertEquals("A A", clients.get(2).name());
    }

    @Test
    void providerWithoutAppointmentsReturnsEmptyList() {
        when(appointmentRepository.findByProvider(mockProvider)).thenReturn(List.of());
        assertTrue(clientQueryService.getClients(new ClientSearchDTO(0, 1000, Optional.empty())).content().isEmpty());
    }

    @Test
    void emailsWithDifferentCasingAreGroupedAsSameClient() {
        LocalDate past = LocalDate.now().minusDays(3);
        when(appointmentRepository.findByProvider(mockProvider)).thenReturn(List.of(
                appointment("Juan", "P", "juan@test.com", "111", past, false),
                appointment("Juan", "P", "JUAN@TEST.COM", "111", past, false)
        ));

        List<ClientSummaryDTO> clients = clientQueryService.getClients(new ClientSearchDTO(0, 1000, Optional.empty())).content();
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

        List<ClientSummaryDTO> clients = clientQueryService.getClients(new ClientSearchDTO(0, 1000, Optional.empty())).content();
        assertEquals(1, clients.size());
        assertEquals(p3.format(DATE_FORMAT), clients.get(0).lastVisit());
        assertEquals(2, clients.get(0).visits());
    }

    @Test
    void userNotFoundInRepositoryReturns401() {
        when(currentUserResolver.getCurrentUser()).thenThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> clientQueryService.getClients(new ClientSearchDTO(0, 1000, Optional.empty())));
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }
}
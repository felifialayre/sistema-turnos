package ar.uba.fi.ingsoft1.product_example.appointment;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ClientService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final AppointmentRepository appointmentRepository;
    private final UserRepository userRepository;

    /**
     * Clientes del prestador logueado, derivados de sus turnos.
     * Se agrupan por email (o por nombre+teléfono si la reserva no tiene email).
     * Solo se incluyen los que ya tienen al menos una visita real (un turno pasado y no cancelado);
     * se ordenan por la última visita, de la más reciente a la más vieja.
     */
    public List<ClientSummaryDTO> getClients() {
        User provider = getCurrentUser();
        LocalDate today = LocalDate.now();

        Map<String, List<Appointment>> grouped = appointmentRepository.findByProvider(provider).stream()
                .collect(Collectors.groupingBy(ClientService::groupingKey));

        return grouped.values().stream()
                .map(appointments -> toClientSummary(appointments, today))
                .filter(client -> client.visits() >= 1) // solo clientes que ya visitaron al menos una vez
                .sorted(Comparator.comparing(
                        ClientService::parseLastVisit,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    @Transactional(readOnly = true)
    public ClientCancellationHistoryDTO getCancellationHistory(String clientId) {
        User provider = getCurrentUser();

        String email = clientId != null && clientId.startsWith("email:")
        ? clientId.substring("email:".length()).trim().toLowerCase()
        : (clientId == null ? null : clientId.trim().toLowerCase());

        List<Appointment> cancelled;
        if (email != null && email.contains("@")) {
            cancelled = appointmentRepository
                    .findCancellationsByClientEmail(email);
        } else {
            cancelled = appointmentRepository.findByProvider(provider).stream()
                    .filter(a -> Boolean.TRUE.equals(a.getCancelled()))
                    .filter(a -> groupingKey(a).equalsIgnoreCase(clientId))
                    .sorted(Comparator.comparing(Appointment::getCancelledAt,
                            Comparator.nullsLast(Comparator.reverseOrder())))
                    .toList();
        }

        int byClient   = (int) cancelled.stream().filter(a -> "CLIENT".equals(a.getCancelledBy())).count();
        int byProvider = (int) cancelled.stream().filter(a -> "PROVIDER".equals(a.getCancelledBy())).count();
        String name = cancelled.isEmpty() ? "" : buildName(cancelled.get(0));

        return new ClientCancellationHistoryDTO(
                clientId, name, cancelled.size(), byClient, byProvider,
                cancelled.stream().map(ClientCancellationDTO::from).toList());
    }


    private static ClientSummaryDTO toClientSummary(List<Appointment> appointments, LocalDate today) {
        // Turno más reciente (cualquiera): de ahí salen nombre, email y teléfono actuales.
        Appointment latest = appointments.stream()
                .max(Comparator.comparing(Appointment::getDate)
                        .thenComparing(a -> a.getStartTime() == null ? LocalTime.MIN : a.getStartTime()))
                .orElseThrow();

        // Visitas reales = turnos pasados (fecha anterior a hoy) y no cancelados.
        LocalTime nowTime = LocalTime.now();
        List<LocalDate> realVisitDates = appointments.stream()
                .filter(a -> a.getDate() != null)
                .filter(a -> !Boolean.TRUE.equals(a.getCancelled()))
                .filter(a -> a.getDate().isBefore(today)
                        || (a.getDate().isEqual(today)
                            && a.getStartTime() != null
                            && !a.getStartTime().isAfter(nowTime)))
                .map(Appointment::getDate)
                .toList();

        LocalDate lastVisit = realVisitDates.stream().max(Comparator.naturalOrder()).orElse(null);

        String email = trimToEmpty(latest.getClientEmail());
        String id = email.isBlank() ? groupingKey(latest) : email.toLowerCase();

        return new ClientSummaryDTO(
                id,
                buildName(latest),
                email,
                trimToEmpty(latest.getClientPhone()),
                realVisitDates.size(),
                lastVisit == null ? null : lastVisit.format(DATE_FORMAT));
    }

    private static String groupingKey(Appointment a) {
        String email = trimToEmpty(a.getClientEmail());
        if (!email.isBlank()) {
            return "email:" + email.toLowerCase();
        }
        // Walk-in sin email: lo identificamos por nombre + teléfono.
        return "anon:" + buildName(a).toLowerCase() + "|" + trimToEmpty(a.getClientPhone());
    }

    private static String buildName(Appointment a) {
        return (trimToEmpty(a.getClientName()) + " " + trimToEmpty(a.getClientLastName())).trim();
    }

    private static LocalDate parseLastVisit(ClientSummaryDTO client) {
        return client.lastVisit() == null ? null : LocalDate.parse(client.lastVisit(), DATE_FORMAT);
    }

    private static String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private User getCurrentUser() {
        JwtUserDetails userDetails = (JwtUserDetails) SecurityContextHolder.getContext().getAuthentication()
                .getPrincipal();
        return userRepository.findByUsername(userDetails.username())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}

package ar.uba.fi.ingsoft1.product_example.client;
import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.ClientCancellationCounterRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.ClientCancellationDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.ClientCancellationHistoryDTO;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import ar.uba.fi.ingsoft1.product_example.shared.PageResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ClientService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final AppointmentRepository appointmentRepository;
    private final UserRepository userRepository;
    private final ClientCancellationCounterRepository counterRepository;

    public PageResponse<ClientSummaryDTO> getClients(ClientSearchDTO filter) {
        User provider = getCurrentUser();
        LocalDate today = LocalDate.now();

        List<ClientSummaryDTO> allItems = appointmentRepository.findByProvider(provider).stream()
                .collect(Collectors.groupingBy(ClientService::groupingKey))
                .values().stream()
                .map(appointments -> toClientSummary(appointments, today))
                .filter(client -> client.visits() >= 1)
                .sorted(Comparator.comparing(
                        ClientService::parseLastVisit,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        long totalElements = allItems.size();
        int startIdx = filter.page() * filter.size();
        int endIdx = Math.min(startIdx + filter.size(), allItems.size());

        List<ClientSummaryDTO> pageContent = allItems.subList(startIdx, endIdx);
        return PageResponse.of(pageContent, filter.page(), filter.size(), totalElements);
    }

    @Transactional(readOnly = true)
    public ClientCancellationHistoryDTO getCancellationHistory(String clientId) {
        User provider = getCurrentUser();

        String email = clientId != null && clientId.startsWith("email:")
                ? clientId.substring("email:".length()).trim().toLowerCase()
                : (clientId == null ? null : clientId.trim().toLowerCase());

        List<Appointment> cancelled;
        if (email != null && email.contains("@")) {
            cancelled = appointmentRepository.findCancellationsByClientEmailAndProvider(email, provider);
        } else {
            cancelled = appointmentRepository.findByProvider(provider).stream()
                    .filter(a -> Boolean.TRUE.equals(a.getCancelled()))
                    .filter(a -> groupingKey(a).equalsIgnoreCase(clientId))
                    .sorted(Comparator.comparing(Appointment::getCancelledAt,
                            Comparator.nullsLast(Comparator.reverseOrder())))
                    .toList();
        }

        int byClient;
        int byProvider;

        if (email != null && email.contains("@")) {
            var counter = counterRepository.findByProviderAndClientEmail(provider, email);
            if (counter.isPresent()) {
                byClient   = counter.get().getByClient();
                byProvider = counter.get().getByProvider();
            } else {
                byClient   = (int) cancelled.stream().filter(a -> "CLIENT".equals(a.getCancelledBy())).count();
                byProvider = (int) cancelled.stream().filter(a -> "PROVIDER".equals(a.getCancelledBy())).count();
            }
        } else {
            byClient   = (int) cancelled.stream().filter(a -> "CLIENT".equals(a.getCancelledBy())).count();
            byProvider = (int) cancelled.stream().filter(a -> "PROVIDER".equals(a.getCancelledBy())).count();
        }

        String name = cancelled.isEmpty() ? "" : buildName(cancelled.get(0));

        return new ClientCancellationHistoryDTO(
                clientId, name, byClient + byProvider, byClient, byProvider,
                cancelled.stream().map(ClientCancellationDTO::from).toList());
    }

    private static ClientSummaryDTO toClientSummary(List<Appointment> appointments, LocalDate today) {
        Appointment latest = appointments.stream()
                .max(Comparator.comparing(Appointment::getDate)
                        .thenComparing(a -> a.getStartTime() == null ? LocalTime.MIN : a.getStartTime()))
                .orElseThrow();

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
        if (!email.isBlank()) return "email:" + email.toLowerCase();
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
        JwtUserDetails userDetails = (JwtUserDetails) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();
        return userRepository.findByUsername(userDetails.username())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
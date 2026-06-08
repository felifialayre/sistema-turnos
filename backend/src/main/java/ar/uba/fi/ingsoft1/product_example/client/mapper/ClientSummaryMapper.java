package ar.uba.fi.ingsoft1.product_example.client.mapper;

import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.client.dto.ClientSummaryDTO;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;

@Component
public class ClientSummaryMapper {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public ClientSummaryDTO toClientSummary(List<Appointment> appointments, LocalDate today) {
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

    public String groupingKey(Appointment a) {
        String email = trimToEmpty(a.getClientEmail());
        if (!email.isBlank()) return "email:" + email.toLowerCase();
        return "anon:" + buildName(a).toLowerCase() + "|" + trimToEmpty(a.getClientPhone());
    }

    public String buildName(Appointment a) {
        return (trimToEmpty(a.getClientName()) + " " + trimToEmpty(a.getClientLastName())).trim();
    }

    public LocalDate parseLastVisit(ClientSummaryDTO client) {
        return client.lastVisit() == null ? null : LocalDate.parse(client.lastVisit(), DATE_FORMAT);
    }

    private String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }
}
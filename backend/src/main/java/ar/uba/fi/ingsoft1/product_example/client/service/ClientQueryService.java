package ar.uba.fi.ingsoft1.product_example.client.service;

import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.client.dto.ClientSearchDTO;
import ar.uba.fi.ingsoft1.product_example.client.dto.ClientSummaryDTO;
import ar.uba.fi.ingsoft1.product_example.client.mapper.ClientSummaryMapper;
import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;
import ar.uba.fi.ingsoft1.product_example.shared.PageResponse;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ClientQueryService {

    private final AppointmentRepository appointmentRepository;
    private final CurrentUserResolver currentUserResolver;
    private final ClientSummaryMapper clientSummaryMapper;

    @Transactional(readOnly = true)
    public PageResponse<ClientSummaryDTO> getClients(ClientSearchDTO filter) {
        User provider = currentUserResolver.getCurrentUser();
        LocalDate today = LocalDate.now();

        List<ClientSummaryDTO> allItems = appointmentRepository.findByProvider(provider).stream()
                .collect(Collectors.groupingBy(clientSummaryMapper::groupingKey))
                .values().stream()
                .map(appointments -> clientSummaryMapper.toClientSummary(appointments, today))
                .filter(client -> client.visits() >= 1)
                .sorted(Comparator.comparing(
                        clientSummaryMapper::parseLastVisit,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        long totalElements = allItems.size();
        int startIdx = filter.page() * filter.size();
        int endIdx = Math.min(startIdx + filter.size(), allItems.size());

        List<ClientSummaryDTO> pageContent = allItems.subList(startIdx, endIdx);
        return PageResponse.of(pageContent, filter.page(), filter.size(), totalElements);
    }
}
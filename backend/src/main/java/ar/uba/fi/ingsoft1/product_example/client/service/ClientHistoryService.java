package ar.uba.fi.ingsoft1.product_example.client.service;

import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.CancellationActor;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.ClientCancellationCounterRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.ClientCancellationDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.ClientCancellationHistoryDTO;
import ar.uba.fi.ingsoft1.product_example.client.mapper.ClientSummaryMapper;
import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ClientHistoryService {

    private final AppointmentRepository appointmentRepository;
    private final ClientCancellationCounterRepository counterRepository;
    private final CurrentUserResolver currentUserResolver;
    private final ClientSummaryMapper clientSummaryMapper;

    @Transactional(readOnly = true)
    public ClientCancellationHistoryDTO getCancellationHistory(String clientId) {
        User provider = currentUserResolver.getCurrentUser();

        String email = clientId != null && clientId.startsWith("email:")
                ? clientId.substring("email:".length()).trim().toLowerCase()
                : (clientId == null ? null : clientId.trim().toLowerCase());

        List<Appointment> cancelled;
        if (email != null && email.contains("@")) {
            cancelled = appointmentRepository.findCancellationsByClientEmailAndProvider(email, provider);
        } else {
            cancelled = appointmentRepository.findByProvider(provider).stream()
                    .filter(a -> Boolean.TRUE.equals(a.getCancelled()))
                    .filter(a -> clientSummaryMapper.groupingKey(a).equalsIgnoreCase(clientId))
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
                byClient   = (int) cancelled.stream().filter(a -> a.getCancelledBy() == CancellationActor.CLIENT).count();
                byProvider = (int) cancelled.stream().filter(a -> a.getCancelledBy() == CancellationActor.PROVIDER).count();
            }
        } else {
            byClient   = (int) cancelled.stream().filter(a -> a.getCancelledBy() == CancellationActor.CLIENT).count();
            byProvider = (int) cancelled.stream().filter(a -> a.getCancelledBy() == CancellationActor.PROVIDER).count();
        }

        String name = cancelled.isEmpty() ? "" : clientSummaryMapper.buildName(cancelled.get(0));

        return new ClientCancellationHistoryDTO(
                clientId, name, byClient + byProvider, byClient, byProvider,
                cancelled.stream().map(ClientCancellationDTO::from).toList());
    }
}
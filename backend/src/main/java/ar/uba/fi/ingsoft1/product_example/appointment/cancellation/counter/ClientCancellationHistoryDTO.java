package ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter;

import java.util.List;

public record ClientCancellationHistoryDTO(
        String clientId,
        String clientName,
        int total,
        int byClient,
        int byProvider,
        List<ClientCancellationDTO> cancellations
) {}

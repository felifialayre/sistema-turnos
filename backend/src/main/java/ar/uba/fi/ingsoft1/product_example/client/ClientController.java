package ar.uba.fi.ingsoft1.product_example.client;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.ClientCancellationHistoryDTO;

import ar.uba.fi.ingsoft1.product_example.shared.PageResponse;
import java.util.List;
import java.util.Optional;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/clients")
@Tag(name = "7 - Clients")
@RequiredArgsConstructor
class ClientController {

    private final ClientService clientService;

    @GetMapping(produces = "application/json")
    @Operation(summary = "List the logged-in provider's clients, derived from their appointments")
    ResponseEntity<PageResponse<ClientSummaryDTO>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sort
    ) {
        ClientSearchDTO filter = new ClientSearchDTO(page, size, Optional.ofNullable(sort));
        return ResponseEntity.ok(clientService.getClients(filter));
    }

    @GetMapping(value = "/{clientId}/cancellations", produces = "application/json")
    @Operation(summary = "Cancellation history for a given client of the logged-in provider")
    ResponseEntity<ClientCancellationHistoryDTO> cancellations(@org.springframework.web.bind.annotation.PathVariable String clientId) {
        return ResponseEntity.ok(clientService.getCancellationHistory(clientId));
    }

}

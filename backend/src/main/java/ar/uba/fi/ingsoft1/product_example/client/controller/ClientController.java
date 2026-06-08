package ar.uba.fi.ingsoft1.product_example.client.controller;

import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.ClientCancellationHistoryDTO;
import ar.uba.fi.ingsoft1.product_example.client.dto.ClientSearchDTO;
import ar.uba.fi.ingsoft1.product_example.client.dto.ClientSummaryDTO;
import ar.uba.fi.ingsoft1.product_example.client.service.ClientHistoryService;
import ar.uba.fi.ingsoft1.product_example.client.service.ClientQueryService;
import ar.uba.fi.ingsoft1.product_example.shared.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/clients")
@Tag(name = "7 - Clients")
@RequiredArgsConstructor
public class ClientController {

    private final ClientQueryService clientQueryService;
    private final ClientHistoryService clientHistoryService;

    @GetMapping(produces = "application/json")
    @Operation(summary = "List the logged-in provider's clients, derived from their appointments")
    public ResponseEntity<PageResponse<ClientSummaryDTO>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sort
    ) {
        ClientSearchDTO filter = new ClientSearchDTO(page, size, Optional.ofNullable(sort));
        return ResponseEntity.ok(clientQueryService.getClients(filter));
    }

    @GetMapping(value = "/{clientId}/cancellations", produces = "application/json")
    @Operation(summary = "Cancellation history for a given client of the logged-in provider")
    public ResponseEntity<ClientCancellationHistoryDTO> cancellations(@PathVariable String clientId) {
        return ResponseEntity.ok(clientHistoryService.getCancellationHistory(clientId));
    }
}
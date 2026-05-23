package ar.uba.fi.ingsoft1.product_example.appointment;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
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
    ResponseEntity<List<ClientSummaryDTO>> list() {
        return ResponseEntity.ok(clientService.getClients());
    }
}

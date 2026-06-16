package ar.uba.fi.ingsoft1.product_example.client.controller;

import ar.uba.fi.ingsoft1.product_example.appointment.CancellationActor;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.ClientCancellationDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.ClientCancellationHistoryDTO;
import ar.uba.fi.ingsoft1.product_example.client.dto.ClientSummaryDTO;
import ar.uba.fi.ingsoft1.product_example.client.service.ClientHistoryService;
import ar.uba.fi.ingsoft1.product_example.client.service.ClientQueryService;
import ar.uba.fi.ingsoft1.product_example.shared.PageResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ClientControllerTest {

    private MockMvc mockMvc;

    @Mock
    private ClientQueryService clientQueryService;

    @Mock
    private ClientHistoryService clientHistoryService;

    @InjectMocks
    private ClientController clientController;

    @BeforeEach
    void setUp() {
        // We configured MockMvc in a "standalone" manner without requiring Spring Boot autoconfiguration
        mockMvc = MockMvcBuilders.standaloneSetup(clientController).build();
    }

    @Test
    void getClientsReturns200WithList() throws Exception {
        var dto = new ClientSummaryDTO("juan@test.com", "Juan Pérez", "juan@test.com", "111", 2, "20/05/2026");
        var response = new PageResponse<>(List.of(dto), 0, 10, 1L, 1);
        
        when(clientQueryService.getClients(any())).thenReturn(response);

        mockMvc.perform(get("/clients").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Juan Pérez"))
                .andExpect(jsonPath("$.content[0].email").value("juan@test.com"))
                .andExpect(jsonPath("$.content[0].visits").value(2))
                .andExpect(jsonPath("$.content[0].lastVisit").value("20/05/2026"));
    }

    @Test
    void getClientsWithEmptyListReturns200WithEmptyArray() throws Exception {
        var response = new PageResponse<ClientSummaryDTO>(List.of(), 0, 10, 0L, 0);
        
        when(clientQueryService.getClients(any())).thenReturn(response);

        mockMvc.perform(get("/clients").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    void responseContainsAllDtoFields() throws Exception {
        var dto = new ClientSummaryDTO("juan@test.com", "Juan Pérez", "juan@test.com", "111", 3, "20/05/2026");
        var response = new PageResponse<>(List.of(dto), 0, 10, 1L, 1);
        
        when(clientQueryService.getClients(any())).thenReturn(response);

        mockMvc.perform(get("/clients").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").exists())
                .andExpect(jsonPath("$.content[0].name").exists())
                .andExpect(jsonPath("$.content[0].email").exists())
                .andExpect(jsonPath("$.content[0].phone").exists())
                .andExpect(jsonPath("$.content[0].visits").exists())
                .andExpect(jsonPath("$.content[0].lastVisit").exists());
    }

    @Test
    void getCancellationHistoryReturns200WithFullShape() throws Exception {
        var cancellation = new ClientCancellationDTO(
                10L,
                LocalDate.of(2026, 5, 20),
                LocalTime.of(10, 0),
                LocalTime.of(10, 30),
                "Corte",
                CancellationActor.CLIENT,
                "Se me complicó",
                LocalDateTime.of(2026, 5, 19, 18, 0));
                
        var history = new ClientCancellationHistoryDTO(
                "juan@test.com", "Juan Pérez", 1, 1, 0, List.of(cancellation));
                
        when(clientHistoryService.getCancellationHistory("juan@test.com")).thenReturn(history);

        mockMvc.perform(get("/clients/juan@test.com/cancellations").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clientId").value("juan@test.com"))
                .andExpect(jsonPath("$.clientName").value("Juan Pérez"))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.byClient").value(1))
                .andExpect(jsonPath("$.byProvider").value(0))
                .andExpect(jsonPath("$.cancellations.length()").value(1))
                .andExpect(jsonPath("$.cancellations[0].appointmentId").value(10))
                .andExpect(jsonPath("$.cancellations[0].serviceName").value("Corte"))
                .andExpect(jsonPath("$.cancellations[0].cancelledBy").value("CLIENT"))
                .andExpect(jsonPath("$.cancellations[0].cancellationReason").value("Se me complicó"));
    }

    @Test
    void getCancellationHistoryWithNoCancellationsReturnsZeroTotalsAndEmptyList() throws Exception {
        var history = new ClientCancellationHistoryDTO(
                "nadie@test.com", "", 0, 0, 0, List.of());
                
        when(clientHistoryService.getCancellationHistory("nadie@test.com")).thenReturn(history);

        mockMvc.perform(get("/clients/nadie@test.com/cancellations").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.cancellations.length()").value(0));
    }
}
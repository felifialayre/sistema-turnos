package ar.uba.fi.ingsoft1.product_example.client;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.ClientCancellationDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.ClientCancellationHistoryDTO;

import ar.uba.fi.ingsoft1.product_example.shared.PageResponse;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;

@WebMvcTest(controllers = ClientController.class)
@Import({SecurityConfig.class, JwtService.class})
class ClientControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ClientService clientService;

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void getClientsAsAdminReturns200WithList() throws Exception {
        var dto = new ClientSummaryDTO("juan@test.com", "Juan Pérez", "juan@test.com", "111", 2, "20/05/2026");
        var response = new PageResponse<>(List.of(dto), 0, 10, 1L, 1);
        when(clientService.getClients(org.mockito.ArgumentMatchers.any())).thenReturn(response);

        mockMvc.perform(get("/clients").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Juan Pérez"))
                .andExpect(jsonPath("$.content[0].email").value("juan@test.com"))
                .andExpect(jsonPath("$.content[0].visits").value(2))
                .andExpect(jsonPath("$.content[0].lastVisit").value("20/05/2026"));
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.USER})
    void getClientsAsRegularUserIsForbidden() throws Exception {
        mockMvc.perform(get("/clients").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedReturns401() throws Exception {
        mockMvc.perform(get("/clients").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void adminWithEmptyListReturns200WithEmptyArray() throws Exception {
        var response = new PageResponse<ClientSummaryDTO>(List.of(), 0, 10, 0L, 0);
        when(clientService.getClients(org.mockito.ArgumentMatchers.any())).thenReturn(response);

        mockMvc.perform(get("/clients").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void responseContainsAllDtoFields() throws Exception {
        var dto = new ClientSummaryDTO("juan@test.com", "Juan Pérez", "juan@test.com", "111", 3, "20/05/2026");
        var response = new PageResponse<>(List.of(dto), 0, 10, 1L, 1);
        when(clientService.getClients(org.mockito.ArgumentMatchers.any())).thenReturn(response);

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
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void getCancellationHistoryAsAdminReturns200WithFullShape() throws Exception {
        var cancellation = new ClientCancellationDTO(
                10L,
                LocalDate.of(2026, 5, 20),
                LocalTime.of(10, 0),
                LocalTime.of(10, 30),
                "Corte",
                "CLIENT",
                "Se me complicó",
                LocalDateTime.of(2026, 5, 19, 18, 0));
        var history = new ClientCancellationHistoryDTO(
                "juan@test.com", "Juan Pérez", 1, 1, 0, List.of(cancellation));
        when(clientService.getCancellationHistory("juan@test.com")).thenReturn(history);

        mockMvc.perform(get("/clients/juan@test.com/cancellations")
                        .contentType(MediaType.APPLICATION_JSON))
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
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void getCancellationHistoryWithNoCancellationsReturnsZeroTotalsAndEmptyList() throws Exception {
        var history = new ClientCancellationHistoryDTO(
                "nadie@test.com", "", 0, 0, 0, List.of());
        when(clientService.getCancellationHistory("nadie@test.com")).thenReturn(history);

        mockMvc.perform(get("/clients/nadie@test.com/cancellations")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.cancellations.length()").value(0));
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.USER})
    void getCancellationHistoryAsRegularUserIsForbidden() throws Exception {
        mockMvc.perform(get("/clients/juan@test.com/cancellations")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    void getCancellationHistoryUnauthenticatedReturns401() throws Exception {
        mockMvc.perform(get("/clients/juan@test.com/cancellations")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());
    }
}
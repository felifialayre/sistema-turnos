package ar.uba.fi.ingsoft1.product_example.appointment;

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
import ar.uba.fi.ingsoft1.product_example.user.UserRole;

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
        when(clientService.getClients()).thenReturn(List.of(
                new ClientSummaryDTO("juan@test.com", "Juan Pérez", "juan@test.com", "111", 2, "20/05/2026")
        ));

        mockMvc.perform(get("/clients").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Juan Pérez"))
                .andExpect(jsonPath("$[0].email").value("juan@test.com"))
                .andExpect(jsonPath("$[0].visits").value(2))
                .andExpect(jsonPath("$[0].lastVisit").value("20/05/2026"));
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
        when(clientService.getClients()).thenReturn(List.of());

        mockMvc.perform(get("/clients").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void responseContainsAllDtoFields() throws Exception {
        when(clientService.getClients()).thenReturn(List.of(
                new ClientSummaryDTO("juan@test.com", "Juan Pérez", "juan@test.com", "111", 3, "20/05/2026")
        ));

        mockMvc.perform(get("/clients").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").exists())
                .andExpect(jsonPath("$[0].name").exists())
                .andExpect(jsonPath("$[0].email").exists())
                .andExpect(jsonPath("$[0].phone").exists())
                .andExpect(jsonPath("$[0].visits").exists())
                .andExpect(jsonPath("$[0].lastVisit").exists());
    }
}
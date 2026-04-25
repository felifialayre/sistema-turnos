package ar.uba.fi.ingsoft1.product_example.catalog;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.user.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = CatalogServiceRestController.class)
@Import({SecurityConfig.class, JwtService.class})
class CatalogServiceRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CatalogServiceService catalogServiceService;

    @Test
    @WithMockUser
    void getExistingServiceById() throws Exception {
        final long id = 1;
        var dto = new CatalogServiceDTO(id, "Corte", 30, "1200.50", true);
        when(catalogServiceService.getServiceById(id)).thenReturn(Optional.of(dto));

        var request = get("/catalog-services/" + id)
                .contentType(MediaType.APPLICATION_JSON);

        mockMvc.perform(request).andExpectAll(
                status().isOk(),
                jsonPath("$.id").value(id),
                jsonPath("$.name").value("Corte"),
                jsonPath("$.durationMinutes").value(30),
                jsonPath("$.price").value("1200.50"),
                jsonPath("$.active").value(true)
        );
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void createServiceSuccessfully() throws Exception {
        var newService = new CatalogServiceCreateDTO("Corte", 30, new BigDecimal("1200.50"));
        var resultService = new CatalogServiceDTO(1L, "Corte", 30, "1200.50", true);
        when(catalogServiceService.createService(newService)).thenReturn(resultService);

        var request = post("/catalog-services")
                .content("{\"name\":\"Corte\",\"durationMinutes\":30,\"price\":\"1200.50\"}")
                .contentType(MediaType.APPLICATION_JSON);

        mockMvc.perform(request).andExpectAll(
                status().isCreated(),
                jsonPath("$.id").value(resultService.id()),
                jsonPath("$.name").value(resultService.name()),
                jsonPath("$.durationMinutes").value(resultService.durationMinutes()),
                jsonPath("$.price").value(resultService.price()),
                jsonPath("$.active").value(true)
        );
    }

    @Test
    @WithMockUser
    void createServiceWithRegularUserIsForbidden() throws Exception {
        var request = post("/catalog-services")
                .content("{\"name\":\"Corte\",\"durationMinutes\":30,\"price\":\"1200.50\"}")
                .contentType(MediaType.APPLICATION_JSON);

        mockMvc.perform(request).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void updateServiceSuccessfully() throws Exception {
        var update = new CatalogServiceUpdateDTO(
                "Corte premium",
                null,
                null,
                null
        );
        var resultService = new CatalogServiceDTO(1L, "Corte premium", 30, "1200.50", true);
        when(catalogServiceService.updateService(1L, update)).thenReturn(Optional.of(resultService));

        var request = patch("/catalog-services/1")
                .content("{\"name\":\"Corte premium\"}")
                .contentType(MediaType.APPLICATION_JSON);

        mockMvc.perform(request).andExpectAll(
                status().isOk(),
                jsonPath("$.name").value("Corte premium"),
                jsonPath("$.price").value("1200.50")
        );
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void deactivateServiceSuccessfullyWithPartialPatch() throws Exception {
        var update = new CatalogServiceUpdateDTO(null, null, null, false);
        var resultService = new CatalogServiceDTO(1L, "Corte", 30, "1200.50", false);
        when(catalogServiceService.updateService(1L, update)).thenReturn(Optional.of(resultService));

        var request = patch("/catalog-services/1")
                .content("{\"active\":false}")
                .contentType(MediaType.APPLICATION_JSON);

        mockMvc.perform(request).andExpectAll(
                status().isOk(),
                jsonPath("$.name").value("Corte"),
                jsonPath("$.active").value(false)
        );
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void rejectsInvalidCreateData() throws Exception {
        var request = post("/catalog-services")
                .content("{\"name\":\"\",\"durationMinutes\":0,\"price\":\"-1\"}")
                .contentType(MediaType.APPLICATION_JSON);

        mockMvc.perform(request).andExpect(status().isBadRequest());
    }
}

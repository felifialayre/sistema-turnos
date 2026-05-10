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
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = CatalogServiceRestController.class)
@Import({SecurityConfig.class, JwtService.class})
class CatalogServiceRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CatalogServiceService catalogServiceService;

    // ────────────────────────────────────────────────────────────────────────
    // GET /catalog-services/{id}
    // ────────────────────────────────────────────────────────────────────────

    @Test
    @WithMockUser
    void getExistingServiceById() throws Exception {
        final long id = 1;
        var dto = new CatalogServiceDTO(id, "Corte", 30, "1200.50", true, false, null, null, null);
        when(catalogServiceService.getServiceById(id)).thenReturn(Optional.of(dto));

        mockMvc.perform(get("/catalog-services/" + id).contentType(MediaType.APPLICATION_JSON))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.id").value(id),
                        jsonPath("$.name").value("Corte"),
                        jsonPath("$.durationMinutes").value(30),
                        jsonPath("$.price").value("1200.50"),
                        jsonPath("$.active").value(true)
                );
    }

    @Test
    @WithMockUser
    void getAbsentServiceByIdReturns404() throws Exception {
        when(catalogServiceService.getServiceById(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/catalog-services/99").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    void getServiceByIdWithoutAuthReturns401Or403() throws Exception {
        mockMvc.perform(get("/catalog-services/1").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().is4xxClientError());
    }

    // ────────────────────────────────────────────────────────────────────────
    // GET /catalog-services
    // ────────────────────────────────────────────────────────────────────────

    @Test
    @WithMockUser
    void getAllServicesReturnsListWhenAuthenticated() throws Exception {
        var s1 = new CatalogServiceDTO(1L, "Corte", 30, "1200.50", true, false, null, null, null);
        var s2 = new CatalogServiceDTO(2L, "Tinte", 60, "2500.00", false, false, null, null, null);
        when(catalogServiceService.getServices(new CatalogServiceSearchDTO(Optional.empty())))
                .thenReturn(List.of(s1, s2));

        mockMvc.perform(get("/catalog-services").contentType(MediaType.APPLICATION_JSON))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(2),
                        jsonPath("$[0].name").value("Corte"),
                        jsonPath("$[1].name").value("Tinte")
                );
    }

    @Test
    @WithMockUser
    void getServicesFilteredByActiveTrue() throws Exception {
        var active = new CatalogServiceDTO(1L, "Corte", 30, "1200.50", true, false, null, null, null);
        when(catalogServiceService.getServices(new CatalogServiceSearchDTO(Optional.of(true))))
                .thenReturn(List.of(active));

        mockMvc.perform(get("/catalog-services").param("active", "true")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(1),
                        jsonPath("$[0].active").value(true)
                );
    }

    @Test
    @WithMockUser
    void getServicesReturnsEmptyList() throws Exception {
        when(catalogServiceService.getServices(new CatalogServiceSearchDTO(Optional.empty())))
                .thenReturn(List.of());

        mockMvc.perform(get("/catalog-services").contentType(MediaType.APPLICATION_JSON))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(0)
                );
    }

    // ────────────────────────────────────────────────────────────────────────
    // POST /catalog-services
    // ────────────────────────────────────────────────────────────────────────

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void createServiceSuccessfully() throws Exception {
        var newService = new CatalogServiceCreateDTO("Corte", 30, new BigDecimal("1200.50"), null, null, null);
        var resultService = new CatalogServiceDTO(1L, "Corte", 30, "1200.50", true, false, null, null, null);
        when(catalogServiceService.createService(newService)).thenReturn(resultService);

        mockMvc.perform(post("/catalog-services")
                        .content("{\"name\":\"Corte\",\"durationMinutes\":30,\"price\":\"1200.50\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpectAll(
                        status().isCreated(),
                        jsonPath("$.id").value(1L),
                        jsonPath("$.name").value("Corte"),
                        jsonPath("$.durationMinutes").value(30),
                        jsonPath("$.price").value("1200.50"),
                        jsonPath("$.active").value(true)
                );
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void createServiceWithDeposit_returns201WithDepositAmount() throws Exception {
        var newService = new CatalogServiceCreateDTO("Corte", 30, new BigDecimal("1200.50"), true, new BigDecimal("50.00"), false);
        var result = new CatalogServiceDTO(1L, "Corte", 30, "1200.50", true, true, "50.00", false, "600.25");
        when(catalogServiceService.createService(newService)).thenReturn(result);

        mockMvc.perform(post("/catalog-services")
                        .content("{\"name\":\"Corte\",\"durationMinutes\":30,\"price\":\"1200.50\",\"depositRequired\":true,\"depositPercentage\":50.00,\"depositRefundable\":false}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpectAll(
                        status().isCreated(),
                        jsonPath("$.depositRequired").value(true),
                        jsonPath("$.depositAmount").value("600.25"),
                        jsonPath("$.depositRefundable").value(false)
                );
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void createServiceWithDepositRequiredButNoPercentage_returns400() throws Exception {
        mockMvc.perform(post("/catalog-services")
                        .content("{\"name\":\"Corte\",\"durationMinutes\":30,\"price\":\"1200.50\",\"depositRequired\":true}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void createServiceWithDepositPercentageOutOfRange_returns400() throws Exception {
        mockMvc.perform(post("/catalog-services")
                        .content("{\"name\":\"Corte\",\"durationMinutes\":30,\"price\":\"1200.50\",\"depositRequired\":true,\"depositPercentage\":150}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser
    void createServiceWithRegularUserIsForbidden() throws Exception {
        mockMvc.perform(post("/catalog-services")
                        .content("{\"name\":\"Corte\",\"durationMinutes\":30,\"price\":\"1200.50\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    void createServiceWithoutAuthIsUnauthorized() throws Exception {
        mockMvc.perform(post("/catalog-services")
                        .content("{\"name\":\"Corte\",\"durationMinutes\":30,\"price\":\"1200.50\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().is4xxClientError());
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void rejectsCreateWithBlankName() throws Exception {
        mockMvc.perform(post("/catalog-services")
                        .content("{\"name\":\"\",\"durationMinutes\":30,\"price\":\"1200.50\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void rejectsCreateWithZeroDuration() throws Exception {
        mockMvc.perform(post("/catalog-services")
                        .content("{\"name\":\"Corte\",\"durationMinutes\":0,\"price\":\"1200.50\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void rejectsCreateWithNegativeDuration() throws Exception {
        mockMvc.perform(post("/catalog-services")
                        .content("{\"name\":\"Corte\",\"durationMinutes\":-5,\"price\":\"1200.50\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void rejectsCreateWithNegativePrice() throws Exception {
        mockMvc.perform(post("/catalog-services")
                        .content("{\"name\":\"Corte\",\"durationMinutes\":30,\"price\":\"-1\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void rejectsCreateWithZeroPrice() throws Exception {
        mockMvc.perform(post("/catalog-services")
                        .content("{\"name\":\"Corte\",\"durationMinutes\":30,\"price\":\"0\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void rejectsCreateWithMissingFields() throws Exception {
        mockMvc.perform(post("/catalog-services")
                        .content("{\"name\":\"Corte\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void rejectsCreateWithMalformedJson() throws Exception {
        mockMvc.perform(post("/catalog-services")
                        .content("{")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    // ────────────────────────────────────────────────────────────────────────
    // PATCH /catalog-services/{id}
    // ────────────────────────────────────────────────────────────────────────

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void updateServiceNameSuccessfully() throws Exception {
        var update = new CatalogServiceUpdateDTO("Corte premium", null, null, null, null, null, null);
        var result = new CatalogServiceDTO(1L, "Corte premium", 30, "1200.50", true, false, null, null, null);
        when(catalogServiceService.updateService(1L, update)).thenReturn(Optional.of(result));

        mockMvc.perform(patch("/catalog-services/1")
                        .content("{\"name\":\"Corte premium\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.name").value("Corte premium"),
                        jsonPath("$.price").value("1200.50")
                );
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void deactivateServiceSuccessfully() throws Exception {
        var update = new CatalogServiceUpdateDTO(null, null, null, false, null, null, null);
        var result = new CatalogServiceDTO(1L, "Corte", 30, "1200.50", false, false, null, null, null);
        when(catalogServiceService.updateService(1L, update)).thenReturn(Optional.of(result));

        mockMvc.perform(patch("/catalog-services/1")
                        .content("{\"active\":false}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.name").value("Corte"),
                        jsonPath("$.active").value(false)
                );
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void updateAbsentServiceReturns404() throws Exception {
        var update = new CatalogServiceUpdateDTO(null, null, null, false, null, null, null);
        when(catalogServiceService.updateService(99L, update)).thenReturn(Optional.empty());

        mockMvc.perform(patch("/catalog-services/99")
                        .content("{\"active\":false}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser
    void updateServiceWithRegularUserIsForbidden() throws Exception {
        mockMvc.perform(patch("/catalog-services/1")
                        .content("{\"active\":false}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    void updateServiceWithoutAuthIsUnauthorized() throws Exception {
        mockMvc.perform(patch("/catalog-services/1")
                        .content("{\"active\":false}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().is4xxClientError());
    }
}

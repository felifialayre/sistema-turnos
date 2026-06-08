package ar.uba.fi.ingsoft1.product_example.catalog;

import ar.uba.fi.ingsoft1.product_example.catalog.controller.CatalogServiceRestController;
import ar.uba.fi.ingsoft1.product_example.catalog.dto.*;
import ar.uba.fi.ingsoft1.product_example.catalog.service.CatalogCommandService;
import ar.uba.fi.ingsoft1.product_example.catalog.service.CatalogQueryService;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.employee.util.SecurityContextHelper;
import ar.uba.fi.ingsoft1.product_example.shared.PageResponse;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;
import org.junit.jupiter.api.BeforeEach;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = CatalogServiceRestController.class)
@Import({SecurityConfig.class, JwtService.class})
class CatalogServiceRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean private CatalogQueryService queryService;
    @MockitoBean private CatalogCommandService commandService;
    @MockitoBean private SecurityContextHelper securityContextHelper;

    private User mockUser;

    @BeforeEach
    void setUp() {
        mockUser = new User();
        mockUser.setId(1L);
        mockUser.setRole(UserRole.ADMIN);
        when(securityContextHelper.getCurrentUser()).thenReturn(mockUser);
    }

    @Test
    @WithMockUser
    void getExistingServiceById() throws Exception {
        var dto = new CatalogServiceDTO(1L, "Corte", 30, "1200.50", true, false, null, null, null, null);
        when(queryService.getServiceById(mockUser, 1L)).thenReturn(Optional.of(dto));

        mockMvc.perform(get("/catalog-services/1").contentType(MediaType.APPLICATION_JSON))
                .andExpectAll(status().isOk(), jsonPath("$.name").value("Corte"));
    }

    @Test
    @WithMockUser
    void getAllServicesReturnsListWhenAuthenticated() throws Exception {
        var s1 = new CatalogServiceDTO(1L, "Corte", 30, "1200.50", true, false, null, null, null, null);
        var response = new PageResponse<>(List.of(s1), 0, 10, 1L, 1);
        when(queryService.getServices(eq(mockUser), any(CatalogServiceSearchDTO.class))).thenReturn(response);

        mockMvc.perform(get("/catalog-services").contentType(MediaType.APPLICATION_JSON))
                .andExpectAll(status().isOk(), jsonPath("$.content.length()").value(1));
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void createServiceSuccessfully() throws Exception {
        var newService = new CatalogServiceCreateDTO("Corte", 30, new BigDecimal("1200.50"), null, null, null, null);
        var resultService = new CatalogServiceDTO(1L, "Corte", 30, "1200.50", true, false, null, null, null, null);
        when(commandService.createService(mockUser, newService)).thenReturn(resultService);

        mockMvc.perform(post("/catalog-services")
                        .content("{\"name\":\"Corte\",\"durationMinutes\":30,\"price\":\"1200.50\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpectAll(status().isCreated(), jsonPath("$.name").value("Corte"));
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void updateServiceNameSuccessfully() throws Exception {
        var result = new CatalogServiceDTO(1L, "Corte premium", 30, "1200.50", true, false, null, null, null, null);
        when(commandService.updateService(eq(mockUser), eq(1L), any(CatalogServiceUpdateDTO.class))).thenReturn(Optional.of(result));

        mockMvc.perform(patch("/catalog-services/1")
                        .content("{\"name\":\"Corte premium\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpectAll(status().isOk(), jsonPath("$.name").value("Corte premium"));
    }
    
    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void updateAbsentServiceReturns404() throws Exception {
        when(commandService.updateService(eq(mockUser), eq(99L), any(CatalogServiceUpdateDTO.class))).thenReturn(Optional.empty());

        mockMvc.perform(patch("/catalog-services/99")
                        .content("{\"active\":false}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.USER})
    void updateServiceWithRegularUserIsForbidden() throws Exception {
        mockMvc.perform(patch("/catalog-services/1")
                        .content("{\"active\":false}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }
    
    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void deleteServiceSuccessfully() throws Exception {
        mockMvc.perform(delete("/catalog-services/1"))
                .andExpect(status().isNoContent());
    }
}
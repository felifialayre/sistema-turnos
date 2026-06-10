package ar.uba.fi.ingsoft1.product_example.user.profile.controller;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;
import ar.uba.fi.ingsoft1.product_example.user.profile.dto.ProviderProfileDTO;
import ar.uba.fi.ingsoft1.product_example.user.profile.service.ProviderProfileService;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.*;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = ProviderProfileController.class)
@Import({SecurityConfig.class, JwtService.class})
class ProviderProfileControllerTest {

    @Autowired private MockMvc mockMvc;
    
    @MockitoBean private ProviderProfileService providerProfileService;

    private final ObjectMapper json = new ObjectMapper();
    private ProviderProfileDTO profileDTO;

    @BeforeEach
    void setUp() {
        // Se corrige el paso de argumentos al DTO
        profileDTO = new ProviderProfileDTO(
            "Pedro G", "prestador@test.com", "Peluquería", 
            "Mi Local", "09:00", "18:00", List.of(1, 2, 3, 4, 5), null, null, null
        );
    }

    private org.springframework.test.web.servlet.request.RequestPostProcessor adminJwt() {
        JwtUserDetails d = new JwtUserDetails("prestador@test.com", UserRole.ADMIN, "Peluquería", "Pedro");
        return authentication(new UsernamePasswordAuthenticationToken(
                d, "n/a", List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
    }

    private org.springframework.test.web.servlet.request.RequestPostProcessor userJwt() {
        JwtUserDetails d = new JwtUserDetails("cliente@test.com", UserRole.USER, "", "Cliente");
        return authentication(new UsernamePasswordAuthenticationToken(
                d, "n/a", List.of(new SimpleGrantedAuthority("ROLE_USER"))));
    }

    @Test
    void getProfileAsAdminReturns200() throws Exception {
        when(providerProfileService.getProfile()).thenReturn(profileDTO);

        mockMvc.perform(get("/profile").with(adminJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("prestador@test.com"))
                .andExpect(jsonPath("$.horarioApertura").value("09:00"));
    }

    @Test
    void getProfileUnauthenticatedReturns401() throws Exception {
        mockMvc.perform(get("/profile"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getProfileAsUserReturns403() throws Exception {
        mockMvc.perform(get("/profile").with(userJwt()))
                .andExpect(status().isForbidden());
    }

    @Test
    void putProfileUpdatesData() throws Exception {
        // Se corrige el paso de argumentos al DTO
        ProviderProfileDTO updatedProfile = new ProviderProfileDTO(
            "Pedro G", "prestador@test.com", "Peluquería", 
            "Local Nuevo", "10:00", "20:00", List.of(1, 2, 3, 4, 5), null, null, null
        );
        
        when(providerProfileService.updateProfile(any())).thenReturn(updatedProfile);

        Map<String, Object> body = new HashMap<>();
        body.put("nombreLocal", "Local Nuevo");
        body.put("horarioApertura", "10:00");
        body.put("horarioCierre", "20:00");

        mockMvc.perform(put("/profile").with(adminJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombreLocal").value("Local Nuevo"))
                .andExpect(jsonPath("$.horarioApertura").value("10:00"))
                .andExpect(jsonPath("$.horarioCierre").value("20:00"));
    }
}
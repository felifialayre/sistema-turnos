package ar.uba.fi.ingsoft1.product_example.user;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.*;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = ProviderProfileController.class)
@Import({SecurityConfig.class, JwtService.class})
class ProviderProfileControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private UserRepository userRepository;

    private final ObjectMapper json = new ObjectMapper();
    private User admin;

    @BeforeEach
    void setUp() {
        admin = new User("prestador@test.com", "hash", UserRole.ADMIN, "Pedro", "G", "Peluquería");
        admin.setId(1L);
        admin.setEnabled(true);
        admin.setHorarioApertura("09:00");
        admin.setHorarioCierre("18:00");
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
        when(userRepository.findByUsername("prestador@test.com")).thenReturn(Optional.of(admin));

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
    void putProfileUpdatesNombreLocal() throws Exception {
        when(userRepository.findByUsername("prestador@test.com")).thenReturn(Optional.of(admin));
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        Map<String, Object> body = new HashMap<>();
        body.put("nombreLocal", "Mi Local");

        mockMvc.perform(put("/profile").with(adminJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombreLocal").value("Mi Local"));
    }

    @Test
    void putProfileUpdatesHorarios() throws Exception {
        when(userRepository.findByUsername("prestador@test.com")).thenReturn(Optional.of(admin));
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        Map<String, Object> body = new HashMap<>();
        body.put("horarioApertura", "09:00");
        body.put("horarioCierre", "18:00");

        mockMvc.perform(put("/profile").with(adminJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.horarioApertura").value("09:00"))
                .andExpect(jsonPath("$.horarioCierre").value("18:00"));
    }

    @Test
    void putProfileUpdatesDiasAtencionAsCsv() throws Exception {
        when(userRepository.findByUsername("prestador@test.com")).thenReturn(Optional.of(admin));
        when(userRepository.save(any(User.class))).thenAnswer(i -> {
            User u = i.getArgument(0);
            assert "1,2,3,4,5".equals(u.getDiasAtencion());
            return u;
        });

        Map<String, Object> body = new HashMap<>();
        body.put("diasAtencion", List.of(1, 2, 3, 4, 5));

        mockMvc.perform(put("/profile").with(adminJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body)))
                .andExpect(status().isOk());
    }

    @Test
    void putProfileUpdatesHorariosPorDiaAsJson() throws Exception {
        when(userRepository.findByUsername("prestador@test.com")).thenReturn(Optional.of(admin));
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        Map<String, Object> body = new HashMap<>();
        Map<String, Map<String, String>> dias = new HashMap<>();
        dias.put("1", Map.of("apertura", "10:00", "cierre", "20:00"));
        body.put("horariosPorDia", dias);

        mockMvc.perform(put("/profile").with(adminJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body)))
                .andExpect(status().isOk());

        verify(userRepository).save(argThat(u ->
                u.getHorariosPorDia() != null && u.getHorariosPorDia().contains("10:00-20:00")));
    }

    @Test
    void putProfileWithNullDiasAtencionDoesNotOverwrite() throws Exception {
        admin.setDiasAtencion("1,2,3");
        when(userRepository.findByUsername("prestador@test.com")).thenReturn(Optional.of(admin));
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        mockMvc.perform(put("/profile").with(adminJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());

        verify(userRepository).save(argThat(u -> "1,2,3".equals(u.getDiasAtencion())));
    }

    @Test
    void putProfileUserNotInRepoReturns401() throws Exception {
        when(userRepository.findByUsername("prestador@test.com")).thenReturn(Optional.empty());

        mockMvc.perform(put("/profile").with(adminJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void putProfileUnauthenticatedReturns401() throws Exception {
        mockMvc.perform(put("/profile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }
}

package ar.uba.fi.ingsoft1.product_example.notification;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.notification.controller.NotificationController;
import ar.uba.fi.ingsoft1.product_example.notification.dto.NotificationDTO;
import ar.uba.fi.ingsoft1.product_example.notification.dto.NotificationSearchDTO;
import ar.uba.fi.ingsoft1.product_example.notification.service.NotificationService;
import ar.uba.fi.ingsoft1.product_example.shared.PageResponse;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;

@WebMvcTest(controllers = NotificationController.class)
@Import({SecurityConfig.class, JwtService.class})
class NotificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private NotificationService notificationService;

    private static final String PROVIDER_EMAIL = "prestador@test.com";

    private RequestPostProcessor jwtProvider() {
        JwtUserDetails details = new JwtUserDetails(PROVIDER_EMAIL, UserRole.ADMIN, "Peluquería", "Prestador");
        return authentication(new UsernamePasswordAuthenticationToken(
                details, "n/a", List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
    }

    @Test
    void listNotificationsReturnsOkWithNotifications() throws Exception {
        NotificationDTO notification1 = new NotificationDTO(
                "1", "Turno cancelado", "Juan canceló su turno",
                LocalDateTime.of(2026, 5, 26, 10, 0), false, "turno", null, false, false
        );
        NotificationDTO notification2 = new NotificationDTO(
                "2", "Nuevo cliente", "María reservó un turno",
                LocalDateTime.of(2026, 5, 25, 15, 30), true, "reserva", null, true, true
        );

        PageResponse<NotificationDTO> response = PageResponse.of(List.of(notification1, notification2), 0, 10, 2L);
        when(notificationService.listForCurrentUser(org.mockito.ArgumentMatchers.any(NotificationSearchDTO.class))).thenReturn(response);

        mockMvc.perform(get("/notifications").with(jwtProvider()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].id").value("1"))
                .andExpect(jsonPath("$.content[0].title").value("Turno cancelado"))
                .andExpect(jsonPath("$.content[0].body").value("Juan canceló su turno"))
                .andExpect(jsonPath("$.content[0].read").value(false))
                .andExpect(jsonPath("$.content[0].type").value("turno"))
                .andExpect(jsonPath("$.content[1].id").value("2"))
                .andExpect(jsonPath("$.content[1].read").value(true));
    }

    @Test
    void listNotificationsReturnsEmptyArrayWhenNoNotifications() throws Exception {
        PageResponse<NotificationDTO> response = PageResponse.of(List.of(), 0, 10, 0L);
        when(notificationService.listForCurrentUser(org.mockito.ArgumentMatchers.any(NotificationSearchDTO.class))).thenReturn(response);

        mockMvc.perform(get("/notifications").with(jwtProvider()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    void listNotificationsWithoutAuthReturns401() throws Exception {
        mockMvc.perform(get("/notifications"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void markAllReadReturns204() throws Exception {
        doNothing().when(notificationService).markAllRead();

        mockMvc.perform(post("/notifications/read-all").with(jwtProvider()))
                .andExpect(status().isNoContent());

        verify(notificationService, times(1)).markAllRead();
    }

    @Test
    void markAllReadWithoutAuthReturns401() throws Exception {
        mockMvc.perform(post("/notifications/read-all"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void listNotificationsCallsServiceOnce() throws Exception {
        PageResponse<NotificationDTO> response = PageResponse.of(List.of(), 0, 10, 0L);
        when(notificationService.listForCurrentUser(org.mockito.ArgumentMatchers.any(NotificationSearchDTO.class))).thenReturn(response);

        mockMvc.perform(get("/notifications").with(jwtProvider()))
                .andExpect(status().isOk());

        verify(notificationService, times(1)).listForCurrentUser(org.mockito.ArgumentMatchers.any(NotificationSearchDTO.class));
    }

    @Test
    void markAllReadCallsServiceOnce() throws Exception {
        doNothing().when(notificationService).markAllRead();

        mockMvc.perform(post("/notifications/read-all").with(jwtProvider()))
                .andExpect(status().isNoContent());

        verify(notificationService, times(1)).markAllRead();
    }

    @Test
    void listNotificationsReturnsCorrectDateFormat() throws Exception {
        NotificationDTO notification = new NotificationDTO(
                "1", "Test", "Test body",
                LocalDateTime.of(2026, 5, 26, 14, 30, 0), false, "turno", null, false, false
        );
        PageResponse<NotificationDTO> response = PageResponse.of(List.of(notification), 0, 10, 1L);
        when(notificationService.listForCurrentUser(org.mockito.ArgumentMatchers.any(NotificationSearchDTO.class))).thenReturn(response);

        mockMvc.perform(get("/notifications").with(jwtProvider()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].date").exists());
    }
}
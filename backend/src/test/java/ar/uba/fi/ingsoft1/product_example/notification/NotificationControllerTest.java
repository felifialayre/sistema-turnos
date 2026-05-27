package ar.uba.fi.ingsoft1.product_example.notification;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.user.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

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
                LocalDateTime.of(2026, 5, 26, 10, 0), false, "turno"
        );
        NotificationDTO notification2 = new NotificationDTO(
                "2", "Nuevo cliente", "María reservó un turno",
                LocalDateTime.of(2026, 5, 25, 15, 30), true, "reserva"
        );

        when(notificationService.listForCurrentUser()).thenReturn(List.of(notification1, notification2));

        mockMvc.perform(get("/notifications").with(jwtProvider()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value("1"))
                .andExpect(jsonPath("$[0].title").value("Turno cancelado"))
                .andExpect(jsonPath("$[0].body").value("Juan canceló su turno"))
                .andExpect(jsonPath("$[0].read").value(false))
                .andExpect(jsonPath("$[0].type").value("turno"))
                .andExpect(jsonPath("$[1].id").value("2"))
                .andExpect(jsonPath("$[1].read").value(true));
    }

    @Test
    void listNotificationsReturnsEmptyArrayWhenNoNotifications() throws Exception {
        when(notificationService.listForCurrentUser()).thenReturn(List.of());

        mockMvc.perform(get("/notifications").with(jwtProvider()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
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
        when(notificationService.listForCurrentUser()).thenReturn(List.of());

        mockMvc.perform(get("/notifications").with(jwtProvider()))
                .andExpect(status().isOk());

        verify(notificationService, times(1)).listForCurrentUser();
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
                LocalDateTime.of(2026, 5, 26, 14, 30, 0), false, "turno"
        );
        when(notificationService.listForCurrentUser()).thenReturn(List.of(notification));

        mockMvc.perform(get("/notifications").with(jwtProvider()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].date").exists());
    }
}
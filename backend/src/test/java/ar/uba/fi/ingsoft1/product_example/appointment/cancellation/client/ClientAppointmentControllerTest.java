package ar.uba.fi.ingsoft1.product_example.appointment.cancellation.client;
import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.ClientCancellationCounterService;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.RefundCalculator;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.notification.dto.AppointmentNotificationContext;
import ar.uba.fi.ingsoft1.product_example.notification.listener.AppointmentNotificationListener;
import ar.uba.fi.ingsoft1.product_example.notification.service.NotificationService;
import ar.uba.fi.ingsoft1.product_example.telegram.notification.TelegramNotificationService;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;

@WebMvcTest(controllers = ClientAppointmentController.class)
@Import({SecurityConfig.class, JwtService.class, ClientAppointmentService.class, RefundCalculator.class,
         AppointmentNotificationListener.class})
class ClientAppointmentControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private AppointmentRepository appointmentRepository;
    @MockitoBean private NotificationService notificationService;
    @MockitoBean private TelegramNotificationService telegramNotificationService;
    @MockitoBean private ClientCancellationCounterService cancellationCounterService;

    private static final String CLIENT_EMAIL = "cliente@test.com";
    private static final Long PROVIDER_ID = 100L;

        private RequestPostProcessor jwtUser() {
        JwtUserDetails details = new JwtUserDetails(CLIENT_EMAIL, UserRole.USER, "", "Cliente");
        return authentication(new UsernamePasswordAuthenticationToken(
                details, "n/a", List.of(new SimpleGrantedAuthority("ROLE_USER"))));
    }

    private Appointment buildAppointment(Long id, String email, boolean cancelled) {
        CatalogService svc = new CatalogService();
        svc.setId(1L);
        svc.setName("Corte");
        svc.setPrice(new BigDecimal("1000"));
        svc.setDepositRequired(false);

        User provider = new User();
        provider.setId(PROVIDER_ID);

        Appointment a = new Appointment();
        a.setId(id);
        a.setProvider(provider);
        a.setCatalogService(svc);
        a.setDate(LocalDate.now().plusDays(1));
        a.setStartTime(LocalTime.of(10, 0));
        a.setEndTime(LocalTime.of(10, 30));
        a.setClientName("Cliente");
        a.setClientLastName("Test");
        a.setClientEmail(email);
        a.setClientPhone("123");
        a.setCreatedManually(false);
        a.setCancelled(cancelled);
        return a;
    }

    @Test
    void getAppointmentsReturnsOwnAppointments() throws Exception {
        when(appointmentRepository.findByClientEmailOrderByDateDescStartTimeDesc(CLIENT_EMAIL))
                .thenReturn(List.of(buildAppointment(1L, CLIENT_EMAIL, false)));

        mockMvc.perform(get("/client/appointments").with(jwtUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].clientEmail").value(CLIENT_EMAIL));
    }

    @Test
    void getAppointmentsWithoutAuthReturns401() throws Exception {
        mockMvc.perform(get("/client/appointments"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deleteOwnActiveAppointmentReturns204AndCancels() throws Exception {
        Appointment a = buildAppointment(5L, CLIENT_EMAIL, false);
        when(appointmentRepository.findById(5L)).thenReturn(Optional.of(a));

        mockMvc.perform(delete("/client/appointments/{id}", 5L).with(jwtUser()))
                .andExpect(status().isNoContent());

        ArgumentCaptor<Appointment> captor = ArgumentCaptor.forClass(Appointment.class);
        verify(appointmentRepository).save(captor.capture());
        Appointment saved = captor.getValue();
        assertThat(saved.getCancelled()).isTrue();
        assertThat(saved.getCancellationReason()).isEqualTo("Cancelado por el cliente");
    }

    @Test
    void deleteAnotherClientsAppointmentReturns403() throws Exception {
        Appointment a = buildAppointment(5L, "otro@test.com", false);
        when(appointmentRepository.findById(5L)).thenReturn(Optional.of(a));

        mockMvc.perform(delete("/client/appointments/{id}", 5L).with(jwtUser()))
                .andExpect(status().isForbidden());
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void deleteNonExistentAppointmentReturns404() throws Exception {
        when(appointmentRepository.findById(99L)).thenReturn(Optional.empty());

        mockMvc.perform(delete("/client/appointments/{id}", 99L).with(jwtUser()))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteAlreadyCancelledAppointmentReturns409() throws Exception {
        Appointment a = buildAppointment(5L, CLIENT_EMAIL, true);
        when(appointmentRepository.findById(5L)).thenReturn(Optional.of(a));

        mockMvc.perform(delete("/client/appointments/{id}", 5L).with(jwtUser()))
                .andExpect(status().isConflict());
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void getAppointmentsReturnsListSortedByDateDesc() throws Exception {
        Appointment newer = buildAppointment(2L, CLIENT_EMAIL, false);
        newer.setDate(LocalDate.now().plusDays(5));
        Appointment older = buildAppointment(1L, CLIENT_EMAIL, false);
        older.setDate(LocalDate.now().plusDays(1));

        when(appointmentRepository.findByClientEmailOrderByDateDescStartTimeDesc(CLIENT_EMAIL))
                .thenReturn(List.of(newer, older));

        mockMvc.perform(get("/client/appointments").with(jwtUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(2))
                .andExpect(jsonPath("$.content[1].id").value(1));
    }

    @Test
    void deleteWithoutAuthReturns401() throws Exception {
        mockMvc.perform(delete("/client/appointments/{id}", 5L))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void cancellationPersistsCancelledTrueAndReason() throws Exception {
        Appointment a = buildAppointment(7L, CLIENT_EMAIL, false);
        when(appointmentRepository.findById(7L)).thenReturn(Optional.of(a));

        mockMvc.perform(delete("/client/appointments/{id}", 7L).with(jwtUser()))
                .andExpect(status().isNoContent());

        verify(appointmentRepository, times(1)).save(argThat(saved ->
                Boolean.TRUE.equals(saved.getCancelled())
                && "Cancelado por el cliente".equals(saved.getCancellationReason())
        ));
    }

    @Test
    void clientCancellationNotifiesProviderWithAppointmentData() throws Exception {
        Appointment a = buildAppointment(8L, CLIENT_EMAIL, false);
        when(appointmentRepository.findById(8L)).thenReturn(Optional.of(a));

        mockMvc.perform(delete("/client/appointments/{id}", 8L).with(jwtUser()))
                .andExpect(status().isNoContent());

        verify(notificationService, times(1)).notifyAppointmentCancelledByClient(
                argThat((AppointmentNotificationContext ctx) ->
                        ctx.providerId().equals(PROVIDER_ID)
                        && ctx.clientName().equals("Cliente")
                        && ctx.clientLastName().equals("Test")
                        && ctx.serviceName().equals("Corte")
                        && ctx.date().equals(a.getDate())
                        && ctx.startTime().equals(a.getStartTime())
                )
        );
    }

    @Test
    void cancellationIsPersistedEvenIfNotificationFails() throws Exception {
        Appointment a = buildAppointment(9L, CLIENT_EMAIL, false);
        when(appointmentRepository.findById(9L)).thenReturn(Optional.of(a));
        doThrow(new RuntimeException("notification failed"))
                .when(notificationService).notifyAppointmentCancelledByClient(
                        any(AppointmentNotificationContext.class));

        mockMvc.perform(delete("/client/appointments/{id}", 9L).with(jwtUser()))
                .andExpect(status().isNoContent());

        verify(appointmentRepository, times(1)).save(argThat(saved ->
                Boolean.TRUE.equals(saved.getCancelled())
        ));
    }
}

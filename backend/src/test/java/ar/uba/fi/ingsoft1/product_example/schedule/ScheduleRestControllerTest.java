package ar.uba.fi.ingsoft1.product_example.schedule;

import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest; // O el paquete autoconfigure correcto
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.web.server.ResponseStatusException;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;

@WebMvcTest(controllers = ScheduleRestController.class)
@Import({SecurityConfig.class, JwtService.class})
class ScheduleRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @MockitoBean
    private ScheduleService scheduleService;

    private static final Long SERVICE_ID = 1L;

    private RequestPostProcessor jwtAdmin() {
        JwtUserDetails details = new JwtUserDetails("admin@test.com", UserRole.ADMIN, "Peluqueria", "Admin");
        return authentication(new UsernamePasswordAuthenticationToken(
                details, "n/a", List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
    }

    private List<ScheduleConfigDTO> buildDefaultScheduleDTOs() {
        return List.of(
                new ScheduleConfigDTO(1L, 1, true, LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0),
                new ScheduleConfigDTO(2L, 2, true, LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0),
                new ScheduleConfigDTO(3L, 3, true, LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0),
                new ScheduleConfigDTO(4L, 4, true, LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0),
                new ScheduleConfigDTO(5L, 5, true, LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0),
                new ScheduleConfigDTO(6L, 6, false, LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0),
                new ScheduleConfigDTO(7L, 7, false, LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0)
        );
    }

    @Test
    void getScheduleReturnsOkWithScheduleList() throws Exception {
        List<ScheduleConfigDTO> schedules = buildDefaultScheduleDTOs();
        when(scheduleService.getSchedule(SERVICE_ID)).thenReturn(schedules);

        mockMvc.perform(get("/catalog-services/{serviceId}/schedules", SERVICE_ID)
                        .with(jwtAdmin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(7))
                .andExpect(jsonPath("$[0].dayOfWeek").value(1))
                .andExpect(jsonPath("$[0].active").value(true))
                .andExpect(jsonPath("$[0].startTime").value("09:00:00"))
                .andExpect(jsonPath("$[0].endTime").value("18:00:00"))
                .andExpect(jsonPath("$[5].dayOfWeek").value(6))
                .andExpect(jsonPath("$[5].active").value(false));
    }

    @Test
    void getScheduleReturnsEmptyListWhenNoSchedules() throws Exception {
        when(scheduleService.getSchedule(SERVICE_ID)).thenReturn(List.of());

        mockMvc.perform(get("/catalog-services/{serviceId}/schedules", SERVICE_ID)
                        .with(jwtAdmin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void getScheduleWithoutAuthReturns401() throws Exception {
        mockMvc.perform(get("/catalog-services/{serviceId}/schedules", SERVICE_ID))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getScheduleReturns404WhenServiceNotFound() throws Exception {
        when(scheduleService.getSchedule(99L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

        mockMvc.perform(get("/catalog-services/{serviceId}/schedules", 99L)
                        .with(jwtAdmin()))
                .andExpect(status().isNotFound());
    }

    @Test
    void getScheduleReturns403WhenForbidden() throws Exception {
        when(scheduleService.getSchedule(SERVICE_ID))
                .thenThrow(new ResponseStatusException(HttpStatus.FORBIDDEN));

        mockMvc.perform(get("/catalog-services/{serviceId}/schedules", SERVICE_ID)
                        .with(jwtAdmin()))
                .andExpect(status().isForbidden());
    }

    @Test
    void getScheduleCallsServiceOnce() throws Exception {
        when(scheduleService.getSchedule(SERVICE_ID)).thenReturn(List.of());

        mockMvc.perform(get("/catalog-services/{serviceId}/schedules", SERVICE_ID)
                        .with(jwtAdmin()))
                .andExpect(status().isOk());

        verify(scheduleService, times(1)).getSchedule(SERVICE_ID);
    }

    @Test
    void updateScheduleReturnsOkWithUpdatedList() throws Exception {
        List<ScheduleConfigDTO> updates = List.of(
                new ScheduleConfigDTO(1L, 1, false, LocalTime.of(10, 0), LocalTime.of(16, 0), 45, 10)
        );
        List<ScheduleConfigDTO> result = buildDefaultScheduleDTOs();
        when(scheduleService.updateSchedule(eq(SERVICE_ID), any())).thenReturn(result);

        mockMvc.perform(put("/catalog-services/{serviceId}/schedules", SERVICE_ID)
                        .with(jwtAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updates)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(7));
    }

    @Test
    void updateScheduleWithEmptyListReturnsOk() throws Exception {
        when(scheduleService.updateSchedule(eq(SERVICE_ID), any())).thenReturn(buildDefaultScheduleDTOs());

        mockMvc.perform(put("/catalog-services/{serviceId}/schedules", SERVICE_ID)
                        .with(jwtAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[]"))
                .andExpect(status().isOk());
    }

    @Test
    void updateScheduleWithoutAuthReturns401() throws Exception {
        mockMvc.perform(put("/catalog-services/{serviceId}/schedules", SERVICE_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[]"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void updateScheduleReturns404WhenServiceNotFound() throws Exception {
        when(scheduleService.updateSchedule(eq(99L), any()))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

        mockMvc.perform(put("/catalog-services/{serviceId}/schedules", 99L)
                        .with(jwtAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[]"))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateScheduleReturns403WhenForbidden() throws Exception {
        when(scheduleService.updateSchedule(eq(SERVICE_ID), any()))
                .thenThrow(new ResponseStatusException(HttpStatus.FORBIDDEN));

        mockMvc.perform(put("/catalog-services/{serviceId}/schedules", SERVICE_ID)
                        .with(jwtAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[]"))
                .andExpect(status().isForbidden());
    }

    @Test
    void updateScheduleReturns400WhenInvalidTimeRange() throws Exception {
        when(scheduleService.updateSchedule(eq(SERVICE_ID), any()))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "La hora de fin debe ser posterior a la de inicio."));

        List<ScheduleConfigDTO> invalidUpdates = List.of(
                new ScheduleConfigDTO(1L, 1, true, LocalTime.of(18, 0), LocalTime.of(9, 0), 30, 0)
        );

        mockMvc.perform(put("/catalog-services/{serviceId}/schedules", SERVICE_ID)
                        .with(jwtAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidUpdates)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateScheduleCallsServiceWithCorrectParameters() throws Exception {
        List<ScheduleConfigDTO> updates = List.of(
                new ScheduleConfigDTO(1L, 1, true, LocalTime.of(10, 0), LocalTime.of(17, 0), 60, 15)
        );
        when(scheduleService.updateSchedule(eq(SERVICE_ID), any())).thenReturn(buildDefaultScheduleDTOs());

        mockMvc.perform(put("/catalog-services/{serviceId}/schedules", SERVICE_ID)
                        .with(jwtAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updates)))
                .andExpect(status().isOk());

        verify(scheduleService, times(1)).updateSchedule(eq(SERVICE_ID), any());
    }

    @Test
    void updateScheduleWithMultipleUpdatesReturnsOk() throws Exception {
        List<ScheduleConfigDTO> updates = List.of(
                new ScheduleConfigDTO(1L, 1, true, LocalTime.of(8, 0), LocalTime.of(20, 0), 30, 0),
                new ScheduleConfigDTO(2L, 2, false, LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0),
                new ScheduleConfigDTO(3L, 3, true, LocalTime.of(10, 0), LocalTime.of(19, 0), 45, 15)
        );
        when(scheduleService.updateSchedule(eq(SERVICE_ID), any())).thenReturn(buildDefaultScheduleDTOs());

        mockMvc.perform(put("/catalog-services/{serviceId}/schedules", SERVICE_ID)
                        .with(jwtAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updates)))
                .andExpect(status().isOk());
    }

    @Test
    void updateScheduleRequiresJsonContentType() throws Exception {
        mockMvc.perform(put("/catalog-services/{serviceId}/schedules", SERVICE_ID)
                        .with(jwtAdmin())
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("[]"))
                .andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void getScheduleWithDifferentServiceIds() throws Exception {
        when(scheduleService.getSchedule(100L)).thenReturn(List.of());
        when(scheduleService.getSchedule(200L)).thenReturn(List.of());

        mockMvc.perform(get("/catalog-services/{serviceId}/schedules", 100L)
                        .with(jwtAdmin()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/catalog-services/{serviceId}/schedules", 200L)
                        .with(jwtAdmin()))
                .andExpect(status().isOk());

        verify(scheduleService).getSchedule(100L);
        verify(scheduleService).getSchedule(200L);
    }
}
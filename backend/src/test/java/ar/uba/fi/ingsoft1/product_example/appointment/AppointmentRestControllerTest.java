package ar.uba.fi.ingsoft1.product_example.appointment;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.user.UserRole;

@WebMvcTest(controllers = AppointmentRestController.class)
@Import({SecurityConfig.class, JwtService.class})
class AppointmentRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AppointmentService appointmentService;

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void createAppointmentReturns201() throws Exception {
        AppointmentDTO resultDto = new AppointmentDTO(
                1L, 10L, "Corte", null, null, LocalDate.of(2025, 10, 10),
                LocalTime.of(10, 0), LocalTime.of(10, 30), "Cliente de prueba", null,
                "cliente@mail.com", null, null, true, false, null, null, false, null, null
        );

        when(appointmentService.createAppointment(any(AppointmentCreateDTO.class))).thenReturn(resultDto);

        mockMvc.perform(post("/appointments")
                        .content("""
                            {
                              "catalogServiceId": 10,
                              "date": "2025-10-10",
                              "startTime": "10:00:00",
                              "clientName": "Cliente de prueba",
                              "clientEmail": "cliente@mail.com"
                            }
                            """)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.clientName").value("Cliente de prueba"));
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void createAppointmentWithMissingFieldsReturns400() throws Exception {
        mockMvc.perform(post("/appointments")
                        .content("""
                            {
                              "startTime": "10:00:00",
                              "clientEmail": "cliente@mail.com"
                            }
                            """)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.USER})
    void createAppointmentWithRegularUserIsForbidden() throws Exception {
        mockMvc.perform(post("/appointments")
                        .content("{\"catalogServiceId\": 10, \"date\": \"2025-10-10\", \"startTime\": \"10:00:00\", \"clientName\": \"Cliente\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser
    void getByDateReturns200WithList() throws Exception {
        AppointmentDTO resultDto = new AppointmentDTO(1L, 10L, "Corte", null, null, LocalDate.of(2025, 10, 10), LocalTime.of(10, 0), LocalTime.of(10, 30), "Cliente", null, null, null, null, true, false, null, null, false, null, null);
        when(appointmentService.getAppointmentsByDate(LocalDate.of(2025, 10, 10))).thenReturn(List.of(resultDto));

        mockMvc.perform(get("/appointments")
                        .param("date", "2025-10-10")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].serviceName").value("Corte"));
    }

    @Test
    @WithMockUser
    void getByDateWithoutParamReturns400() throws Exception {
        mockMvc.perform(get("/appointments")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser
    void getByRangeReturns200() throws Exception {
        when(appointmentService.getAppointmentsByRange(LocalDate.of(2025, 10, 10), LocalDate.of(2025, 10, 15)))
                .thenReturn(List.of());

        mockMvc.perform(get("/appointments/range")
                        .param("from", "2025-10-10")
                        .param("to", "2025-10-15")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @WithMockUser
    void getAvailableSlotsReturns200() throws Exception {
        when(appointmentService.getAvailableSlots(eq(10L), eq(LocalDate.of(2025, 10, 10)), any()))
                .thenReturn(List.of("10:00", "10:30"));

        mockMvc.perform(get("/appointments/available-slots")
                        .param("serviceId", "10")
                        .param("date", "2025-10-10")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0]").value("10:00"));
    }

    @Test
    @WithMockUser
    void cancelAppointmentReturns204() throws Exception {
        doNothing().when(appointmentService).cancelAppointment(1L);

        mockMvc.perform(delete("/appointments/1")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser
    void previewBlockDayReturns200() throws Exception {
        BlockDayPreviewDTO preview = new BlockDayPreviewDTO(2, List.of("Client 1", "Client 2"), false);
        when(appointmentService.previewBlockDay(LocalDate.of(2025, 10, 10), null)).thenReturn(preview);

        mockMvc.perform(get("/appointments/block-day/preview")
                        .param("date", "2025-10-10")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.affectedAppointments").value(2))
                .andExpect(jsonPath("$.clientNames[0]").value("Client 1"));
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void blockDayReturns204() throws Exception {
        doNothing().when(appointmentService).blockDay(any(BlockDayDTO.class), eq(true));

        mockMvc.perform(post("/appointments/block-day")
                        .content("""
                            {
                              "date": "2025-10-10",
                              "reason": "Vacation"
                            }
                            """)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void blockDayWithoutDateReturns400() throws Exception {
        mockMvc.perform(post("/appointments/block-day")
                        .content("{\"reason\": \"Missing date\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void blockTimeRangeReturns201() throws Exception {
        BlockedTimeRangeDTO resultDto = new BlockedTimeRangeDTO(1L, LocalDate.of(2025, 10, 10), LocalTime.of(13, 0), LocalTime.of(14, 0), null, null, "Lunch");

        when(appointmentService.createBlockedTimeRange(any(BlockTimeRangeCreateDTO.class))).thenReturn(resultDto);

        mockMvc.perform(post("/appointments/block-time-range")
                        .content("""
                            {
                              "date": "2025-10-10",
                              "startTime": "13:00",
                              "endTime": "14:00",
                              "reason": "Lunch"
                            }
                            """)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.reason").value("Lunch"));
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void deleteTimeRangeReturns204() throws Exception {
        doNothing().when(appointmentService).deleteBlockedTimeRange(1L);

        mockMvc.perform(delete("/appointments/block-time-range/1")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser
    void getBlockedTimeRangesReturns200() throws Exception {
        BlockedTimeRangeDTO resultDto = new BlockedTimeRangeDTO(1L, LocalDate.of(2025, 10, 10), LocalTime.of(13, 0), LocalTime.of(14, 0), null, null, "Lunch");
        
        when(appointmentService.getBlockedTimeRangesInRange(LocalDate.of(2025, 10, 10), LocalDate.of(2025, 10, 15), null))
                .thenReturn(List.of(resultDto));

        mockMvc.perform(get("/appointments/block-time-range")
                        .param("from", "2025-10-10")
                        .param("to", "2025-10-15")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].reason").value("Lunch"));
    }
}

package ar.uba.fi.ingsoft1.product_example.public_booking.controller;

import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentCreateDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.SlotHoldCreateDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.SlotHoldDTO;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.public_booking.dto.PublicProviderDTO;
import ar.uba.fi.ingsoft1.product_example.public_booking.service.PublicBookingService;
import ar.uba.fi.ingsoft1.product_example.public_booking.service.PublicEmployeeService;
import ar.uba.fi.ingsoft1.product_example.public_booking.service.PublicProviderService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest; // Import restaurado a la versión de tu proyecto
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import ar.uba.fi.ingsoft1.product_example.shared.exception.ResourceNotFoundException;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = PublicProviderController.class)
@Import({SecurityConfig.class, JwtService.class})
class PublicProviderControllerTest {

    @Autowired private MockMvc mockMvc;
    private final ObjectMapper json = new ObjectMapper().findAndRegisterModules();

    @MockitoBean private PublicProviderService publicProviderService;
    @MockitoBean private PublicEmployeeService publicEmployeeService;
    @MockitoBean private PublicBookingService publicBookingService;

    @Test
    void getProvider_Returns200WithData() throws Exception {
        PublicProviderDTO mockDto = new PublicProviderDTO("Juan", "Peluquería", null, 1, List.of(), 
                null, null, null, null, null, true);
        
        when(publicProviderService.getProviderDetails("juan")).thenReturn(mockDto);

        mockMvc.perform(get("/public/providers/{slug}", "juan"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rubro").value("Peluquería"))
                .andExpect(jsonPath("$.bookingReady").value(true));
    }

    @Test
    void getProvider_NotFoundReturns404() throws Exception {
        when(publicProviderService.getProviderDetails("noexiste"))
                .thenThrow(new ResourceNotFoundException("Prestador no encontrado."));

        mockMvc.perform(get("/public/providers/{slug}", "noexiste"))
                .andExpect(status().isNotFound());
    }

    @Test
    void createAppointment_Returns201() throws Exception {
        AppointmentCreateDTO input = new AppointmentCreateDTO(10L, null, LocalDate.now().plusDays(1), LocalTime.of(10, 0),
                "Cliente", "Test", "c@t.com", "111", null, null, null, null, null, "TKN");
        
        AppointmentDTO returned = new AppointmentDTO(1L, 10L, "Corte", null, null,
                LocalDate.now().plusDays(1), LocalTime.of(10, 0), LocalTime.of(10, 30),
                "Cliente", "Test", "c@t.com", "111", null, false, false, null, null, false, null, false,
                null, null, null, null, null, null, null);

        when(publicBookingService.createAppointment(eq("juan"), any(), eq("TKN"))).thenReturn(returned);

        mockMvc.perform(post("/public/providers/{slug}/appointments", "juan")
                        .param("holdToken", "TKN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(input)))
                .andExpect(status().isCreated());
    }

    @Test
    void createSlotHold_Returns201() throws Exception {
        SlotHoldCreateDTO input = new SlotHoldCreateDTO(10L, null, LocalDate.now().plusDays(1), LocalTime.of(10, 0));
        SlotHoldDTO mockDto = new SlotHoldDTO("TKN-123", null, LocalDate.now().plusDays(1), LocalTime.of(10, 0), LocalTime.of(10, 30), 600L);
        
        when(publicBookingService.createSlotHold(eq("juan"), any())).thenReturn(mockDto);

        mockMvc.perform(post("/public/providers/{slug}/slot-holds", "juan")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(input)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").value("TKN-123"));
    }
}
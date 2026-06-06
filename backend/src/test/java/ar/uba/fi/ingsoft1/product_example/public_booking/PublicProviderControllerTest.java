package ar.uba.fi.ingsoft1.product_example.public_booking;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.web.server.ResponseStatusException;

import com.fasterxml.jackson.databind.ObjectMapper;

import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentCreateDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentService;
import ar.uba.fi.ingsoft1.product_example.appointment.SlotHoldCreateDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.SlotHoldDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.SlotHoldService;
import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.repository.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfig;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfigRepository;
import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.UserRole;

@WebMvcTest(controllers = PublicProviderController.class)
@Import({SecurityConfig.class, JwtService.class, ar.uba.fi.ingsoft1.product_example.appointment.LocalScheduleService.class})
class PublicProviderControllerTest {

    @Autowired private MockMvc mockMvc;
    private final ObjectMapper json = new ObjectMapper().findAndRegisterModules();

    @MockitoBean private UserRepository userRepository;
    @MockitoBean private CatalogServiceRepository catalogServiceRepository;
    @MockitoBean private AppointmentService appointmentService;
    @MockitoBean private SlotHoldService slotHoldService;
    @MockitoBean private EmployeeRepository employeeRepository;
    @MockitoBean private ScheduleConfigRepository scheduleConfigRepository;

    private User provider;
    private CatalogService service;

    @BeforeEach
    void setUp() {
        provider = new User();
        provider.setId(1L);
        provider.setUsername("juan@test.com");
        provider.setRole(UserRole.ADMIN);
        provider.setNombre("Juan");
        provider.setRubro("Peluquería");

        service = new CatalogService();
        service.setId(10L);
        service.setName("Corte");
        service.setUser(provider);
        service.setActive(true);
        service.setDurationMinutes(30);
        service.setPrice(new BigDecimal("1000"));
        service.setDepositRequired(false);

        when(userRepository.findAll()).thenReturn(List.of(provider));
    }

    @Test
    void getProvider_existingSlugReturns200WithData() throws Exception {
        when(catalogServiceRepository.findByUserAndActive(provider, true)).thenReturn(List.of(service));

        mockMvc.perform(get("/public/providers/{slug}", "juan"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rubro").value("Peluquería"));
    }

    @Test
    void getProvider_unknownSlugReturns404() throws Exception {
        mockMvc.perform(get("/public/providers/{slug}", "noexiste"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getProvider_conJornadaConfigurada_devuelveBookingReadyTrue() throws Exception {
        provider.setDiasAtencion("1,2,3,4,5");
        provider.setHorariosPorDia("{\"1\":\"09:00-18:00\"}");
        when(catalogServiceRepository.findByUserAndActive(provider, true)).thenReturn(List.of(service));

        mockMvc.perform(get("/public/providers/{slug}", "juan"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingReady").value(true));
    }

    @Test
    void getProvider_sinJornadaConfigurada_devuelveBookingReadyFalse() throws Exception {
        // provider con diasAtencion, horariosPorDia, horarioApertura/Cierre todos en null
        when(catalogServiceRepository.findByUserAndActive(provider, true)).thenReturn(List.of(service));

        mockMvc.perform(get("/public/providers/{slug}", "juan"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingReady").value(false));
    }

    @Test
    void getActiveDaysReturnsListOfWeekDays() throws Exception {
        // El provider necesita jornada del local que cubra los días que el servicio activa,
        // si no la intersección los recorta.
        provider.setDiasAtencion("1,2,3,4,5,6,7");
        provider.setHorariosPorDia(
                "{\"1\":\"00:00-23:59\",\"2\":\"00:00-23:59\",\"3\":\"00:00-23:59\","
              + "\"4\":\"00:00-23:59\",\"5\":\"00:00-23:59\",\"6\":\"00:00-23:59\",\"7\":\"00:00-23:59\"}");

        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(service));
        ScheduleConfig c1 = new ScheduleConfig(); c1.setDayOfWeek(1); c1.setActive(true);
        ScheduleConfig c2 = new ScheduleConfig(); c2.setDayOfWeek(7); c2.setActive(true); // Sunday → 0
        ScheduleConfig c3 = new ScheduleConfig(); c3.setDayOfWeek(3); c3.setActive(false);
        when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(service))
                .thenReturn(List.of(c1, c2, c3));

        mockMvc.perform(get("/public/providers/{slug}/services/{id}/active-days", "juan", 10L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0]").value(1))
                .andExpect(jsonPath("$[1]").value(0));
    }

    @Test
    void getActiveDays_intersectaConJornadaDelLocal() throws Exception {
        // Local abierto Lu-Vi; servicio activo todos los días (Lu-Do).
        provider.setDiasAtencion("1,2,3,4,5");
        provider.setHorariosPorDia(
                "{\"1\":\"09:00-18:00\",\"2\":\"09:00-18:00\",\"3\":\"09:00-18:00\","
              + "\"4\":\"09:00-18:00\",\"5\":\"09:00-18:00\"}");

        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(service));
        List<ScheduleConfig> allWeek = new java.util.ArrayList<>();
        for (int i = 1; i <= 7; i++) {
            ScheduleConfig c = new ScheduleConfig();
            c.setDayOfWeek(i);
            c.setActive(true);
            allWeek.add(c);
        }
        when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(service))
                .thenReturn(allWeek);

        mockMvc.perform(get("/public/providers/{slug}/services/{id}/active-days", "juan", 10L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$[0]").value(1))
                .andExpect(jsonPath("$[1]").value(2))
                .andExpect(jsonPath("$[2]").value(3))
                .andExpect(jsonPath("$[3]").value(4))
                .andExpect(jsonPath("$[4]").value(5));
    }

    @Test
    void getActiveDays_localSinJornada_devuelveListaVacia() throws Exception {
        // provider sin diasAtencion / horariosPorDia / horarioApertura/Cierre.
        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(service));
        ScheduleConfig c1 = new ScheduleConfig(); c1.setDayOfWeek(1); c1.setActive(true);
        when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(service))
                .thenReturn(List.of(c1));

        mockMvc.perform(get("/public/providers/{slug}/services/{id}/active-days", "juan", 10L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void getActiveDays_diaListadoSinHorasNiPerDiaNiGeneral_seExcluye() throws Exception {
        // diasAtencion incluye Lu y Ma, pero solo Lu tiene per-día y no hay general.
        // Ma debería quedar excluido aunque el servicio lo tenga activo.
        provider.setDiasAtencion("1,2");
        provider.setHorariosPorDia("{\"1\":\"09:00-18:00\"}");

        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(service));
        ScheduleConfig c1 = new ScheduleConfig(); c1.setDayOfWeek(1); c1.setActive(true);
        ScheduleConfig c2 = new ScheduleConfig(); c2.setDayOfWeek(2); c2.setActive(true);
        when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(service))
                .thenReturn(List.of(c1, c2));

        mockMvc.perform(get("/public/providers/{slug}/services/{id}/active-days", "juan", 10L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0]").value(1));
    }

    @Test
    void getEmployeesForServiceReturnsAssignedEmployees() throws Exception {
        Employee emp = new Employee();
        emp.setId(50L);
        emp.setName("Ana");
        emp.setRole("Estilista");
        emp.setUser(provider);
        emp.setActive(true);
        emp.setDeleted(false);
        emp.setAssignedServices(new HashSet<>(List.of(service)));

        when(employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true)).thenReturn(List.of(emp));

        mockMvc.perform(get("/public/providers/{slug}/employees", "juan").param("serviceId", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Ana"));
    }

    @Test
    void getAvailableSlotsReturnsListOfTimes() throws Exception {
        when(appointmentService.getAvailableSlotsForProvider(eq(provider), eq(10L), any(LocalDate.class), isNull(), isNull()))
                .thenReturn(List.of("09:00", "09:30"));

        mockMvc.perform(get("/public/providers/{slug}/available-slots", "juan")
                        .param("serviceId", "10")
                        .param("date", LocalDate.now().plusDays(1).toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void getAvailableSlotsWithHoldTokenForwardsParam() throws Exception {
        when(appointmentService.getAvailableSlotsForProvider(eq(provider), eq(10L), any(LocalDate.class), isNull(), eq("TKN")))
                .thenReturn(List.of("10:00"));

        mockMvc.perform(get("/public/providers/{slug}/available-slots", "juan")
                        .param("serviceId", "10")
                        .param("date", LocalDate.now().plusDays(1).toString())
                        .param("holdToken", "TKN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value("10:00"));
    }

    private AppointmentCreateDTO sampleCreate() {
        return new AppointmentCreateDTO(10L, null, LocalDate.now().plusDays(1), LocalTime.of(10, 0),
                "Cliente", "Test", "c@t.com", "111", null, null, null, null, null, null);
    }

    @Test
    void createAppointmentWithoutHoldTokenReturns201() throws Exception {
        AppointmentDTO returned = new AppointmentDTO(1L, 10L, "Corte", null, null,
                LocalDate.now().plusDays(1), LocalTime.of(10, 0), LocalTime.of(10, 30),
                "Cliente", "Test", "c@t.com", "111", null, false, false, null, null, false, null, false,
                null, null, null, null, null, null, null);


        mockMvc.perform(post("/public/providers/{slug}/appointments", "juan")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(sampleCreate())))
                .andExpect(status().isCreated());
    }

    @Test
    void createAppointmentWithValidHoldTokenReturns201() throws Exception {
        AppointmentDTO returned = new AppointmentDTO(1L, 10L, "Corte", null, null,
                LocalDate.now().plusDays(1), LocalTime.of(10, 0), LocalTime.of(10, 30),
                "Cliente", "Test", "c@t.com", "111", null, false, false, null, null, false, null, false,
                null, null, null, null, null, null, null);
        when(appointmentService.createPublicAppointment(eq(provider), any(), eq("TKN"))).thenReturn(returned);

        mockMvc.perform(post("/public/providers/{slug}/appointments", "juan")
                        .param("holdToken", "TKN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(sampleCreate())))
                .andExpect(status().isCreated());
    }

    @Test
    void createAppointmentWithExpiredHoldTokenReturns410() throws Exception {
        when(appointmentService.createPublicAppointment(any(), any(), eq("EXPIRED")))
                .thenThrow(new ResponseStatusException(HttpStatus.GONE, "Hold expirado"));

        mockMvc.perform(post("/public/providers/{slug}/appointments", "juan")
                        .param("holdToken", "EXPIRED")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(sampleCreate())))
                .andExpect(status().isGone());
}

    @Test
    void createSlotHoldReturns201WithToken() throws Exception {
        SlotHoldDTO dto = new SlotHoldDTO("TKN-123", null,
                LocalDate.now().plusDays(1), LocalTime.of(10, 0), LocalTime.of(10, 30), 600L);
        when(slotHoldService.createHold(eq(provider), any())).thenReturn(dto);

        SlotHoldCreateDTO body = new SlotHoldCreateDTO(10L, null, LocalDate.now().plusDays(1), LocalTime.of(10, 0));

        mockMvc.perform(post("/public/providers/{slug}/slot-holds", "juan")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").value("TKN-123"));
    }

    @Test
    void getSlotHoldValidTokenReturns200() throws Exception {
        SlotHoldDTO dto = new SlotHoldDTO("TKN", null,
                LocalDate.now().plusDays(1), LocalTime.of(10, 0), LocalTime.of(10, 30), 500L);
        when(slotHoldService.getActiveHold("TKN")).thenReturn(dto);

        mockMvc.perform(get("/public/providers/{slug}/slot-holds/{token}", "juan", "TKN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("TKN"));
    }

    @Test
    void deleteSlotHoldReturns204() throws Exception {
        doNothing().when(slotHoldService).releaseHold("TKN");

        mockMvc.perform(delete("/public/providers/{slug}/slot-holds/{token}", "juan", "TKN"))
                .andExpect(status().isNoContent());
    }

    @Test
    void slugMatchingIsCaseInsensitive() throws Exception {
        when(catalogServiceRepository.findByUserAndActive(provider, true)).thenReturn(List.of());

        mockMvc.perform(get("/public/providers/{slug}", "JUAN"))
                .andExpect(status().isOk());
    }
}

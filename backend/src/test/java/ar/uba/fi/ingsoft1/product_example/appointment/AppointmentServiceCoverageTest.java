package ar.uba.fi.ingsoft1.product_example.appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.availability.LocalScheduleService;
import ar.uba.fi.ingsoft1.product_example.appointment.availability.SlotAvailabilityService;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.Block;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.BlockRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.SlotHold;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.SlotHoldRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.SlotHoldService;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.RefundCalculator;
import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.repository.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeAvailabilityConfigRepository;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.employee.entity.EmployeeAvailabilityConfig;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfig;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfigRepository;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.repository.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;

@ExtendWith(MockitoExtension.class)
public class AppointmentServiceCoverageTest {

    @Mock private AppointmentRepository appointmentRepository;
    @Mock private CatalogServiceRepository catalogServiceRepository;
    @Mock private ScheduleConfigRepository scheduleConfigRepository;
    @Mock private UserRepository userRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private EmployeeAvailabilityConfigRepository availabilityRepository;


    @Mock
    private BlockRepository blockRepository;

    @Mock
    private SlotHoldRepository slotHoldRepository;

    @Mock private SlotHoldService slotHoldService;
    @Mock private CurrentUserResolver currentUserResolver;

    @org.mockito.Spy private LocalScheduleService localScheduleService = new LocalScheduleService();
    @org.mockito.Spy private RefundCalculator refundCalculator = new RefundCalculator();

    @InjectMocks
    private AppointmentService appointmentService;

    @InjectMocks
    private SlotAvailabilityService slotAvailabilityService;

    private User provider;
    private CatalogService mockService;
    private Employee mockEmployee;

    @BeforeEach
    void setUp() {
        provider = new User("prestador@test.com", "pass", UserRole.ADMIN);
        provider.setId(1L);
        // Jornada del local full-week para que estos tests no entren en el control nuevo.
        provider.setDiasAtencion("1,2,3,4,5,6,7");
        provider.setHorariosPorDia(
                "{\"1\":\"00:00-23:59\",\"2\":\"00:00-23:59\",\"3\":\"00:00-23:59\","
              + "\"4\":\"00:00-23:59\",\"5\":\"00:00-23:59\",\"6\":\"00:00-23:59\",\"7\":\"00:00-23:59\"}");

        JwtUserDetails jwtUser = new JwtUserDetails("prestador@test.com", UserRole.ADMIN, "Peluquería", "Prestador de prueba");
        Authentication authentication = mock(Authentication.class);
        lenient().when(authentication.getPrincipal()).thenReturn(jwtUser);
        SecurityContext securityContext = mock(SecurityContext.class);
        lenient().when(securityContext.getAuthentication()).thenReturn(authentication);
        SecurityContextHolder.setContext(securityContext);

        lenient().when(userRepository.findByUsername("prestador@test.com")).thenReturn(Optional.of(provider));
        lenient().when(currentUserResolver.get()).thenReturn(provider);

        // Delega en la lógica real de SlotHoldService para mantener semántica de holds activos y filtros.
        lenient().when(slotHoldService.findActiveHolds(any(), any(), any())).thenAnswer(inv -> {
            User p = inv.getArgument(0);
            LocalDate d = inv.getArgument(1);
            String excludeToken = inv.getArgument(2);
            return slotHoldRepository.findByProviderAndDateAndExpiresAtAfter(p, d, LocalDateTime.now())
                    .stream()
                    .filter(h -> excludeToken == null || !excludeToken.equals(h.getToken()))
                    .toList();
        });
        lenient().when(slotHoldService.filterHoldsByEmployee(any(), any())).thenAnswer(inv -> {
            List<SlotHold> holds = inv.getArgument(0);
            Long employeeId = inv.getArgument(1);
            if (holds == null) return List.of();
            return holds.stream()
                    .filter(h -> employeeId == null
                            ? h.getEmployee() == null
                            : h.getEmployee() != null && h.getEmployee().getId().equals(employeeId))
                    .toList();
        });

        mockService = new CatalogService("Corte", 30, BigDecimal.valueOf(1000), provider);
        mockService.setId(10L);

        mockEmployee = new Employee("Juan", null, "Peluquero", "123", null, provider);
        mockEmployee.setId(100L);
        mockEmployee.setAssignedServices(new HashSet<>(List.of(mockService)));
    }


    @Test
    void getAppointmentsByDate_ReturnsMappedList() {
        LocalDate date = LocalDate.now();
        Appointment appt = new Appointment(mockService, provider, null, date, LocalTime.of(10, 0), LocalTime.of(10, 30), "Cliente", null, null, null, null, true);
        when(appointmentRepository.findByProviderAndDate(provider, date)).thenReturn(List.of(appt));

        List<AppointmentDTO> result = appointmentService.getAppointmentsByDate(date);

        assertEquals(1, result.size());
        assertEquals("Cliente", result.get(0).clientName());
    }

    @Test
    void getAppointmentsByRange_ReturnsMappedList() {
        LocalDate from = LocalDate.now();
        LocalDate to = from.plusDays(2);
        Appointment appt = new Appointment(mockService, provider, null, from, LocalTime.of(10, 0), LocalTime.of(10, 30), "Cliente", null, null, null, null, true);
        when(appointmentRepository.findByProviderAndDateBetween(provider, from, to)).thenReturn(List.of(appt));

        List<AppointmentDTO> result = appointmentService.getAppointmentsByRange(from, to);

        assertEquals(1, result.size());
    }

    @Test
    void getAvailableSlots_ServiceNotFound_Throws404() {
        when(catalogServiceRepository.findById(99L)).thenReturn(Optional.empty());
        
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, 
            () -> slotAvailabilityService.getAvailableSlots(99L, LocalDate.now(), null));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void getAvailableSlots_ServiceBelongsToOtherProvider_Throws403() {
        User otherProvider = new User("otro@test.com", "pass", UserRole.ADMIN);
        otherProvider.setId(2L);
        CatalogService otherService = new CatalogService("Otro", 30, BigDecimal.TEN, otherProvider);
        otherService.setId(20L);
        when(catalogServiceRepository.findById(20L)).thenReturn(Optional.of(otherService));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, 
            () -> slotAvailabilityService.getAvailableSlots(20L, LocalDate.now(), null));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void getAvailableSlots_NoScheduleConfig_ReturnsEmptyList() {
        LocalDate date = LocalDate.now();
        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(mockService));
        when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(mockService)).thenReturn(List.of());

        List<String> slots = slotAvailabilityService.getAvailableSlots(10L, date, null);
        assertTrue(slots.isEmpty());
    }


    @Test
    void getAvailableSlots_WithEmployee_EmployeeForbidden_Throws403() {
        LocalDate date = LocalDate.now();
        User otherProvider = new User("otro@test.com", "pass", UserRole.ADMIN);
        otherProvider.setId(2L);
        Employee otherEmployee = new Employee("Pedro", null, "Rol", "123", null, otherProvider);
        otherEmployee.setId(200L);

        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(mockService));
        
        ScheduleConfig sc = new ScheduleConfig(1L, mockService, date.getDayOfWeek().getValue(), true, LocalTime.of(9,0), LocalTime.of(18,0), 30, 0);
        when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(mockService)).thenReturn(List.of(sc));
        when(employeeRepository.findById(200L)).thenReturn(Optional.of(otherEmployee));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, 
            () -> slotAvailabilityService.getAvailableSlots(10L, date, 200L));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void getAvailableSlots_WithEmployee_CalculatesAndFiltersPastSlots() {
        ZoneId zone = ZoneId.of("America/Argentina/Buenos_Aires");
        LocalDate today = ZonedDateTime.now(zone).toLocalDate();
        
        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(mockService));
        
        ScheduleConfig sc = new ScheduleConfig(1L, mockService, today.getDayOfWeek().getValue(), true, LocalTime.of(8,0), LocalTime.of(18,0), 30, 0);
        when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(mockService)).thenReturn(List.of(sc));
        
        when(employeeRepository.findById(100L)).thenReturn(Optional.of(mockEmployee));
        
        EmployeeAvailabilityConfig empConfig = new EmployeeAvailabilityConfig(1L, mockEmployee, today.getDayOfWeek().getValue(), true, LocalTime.of(8,0), LocalTime.of(20,0), false, null, null);
        when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(mockEmployee)).thenReturn(List.of(empConfig));
        
        Appointment existing = new Appointment(mockService, provider, mockEmployee, today, LocalTime.of(9, 0), LocalTime.of(9, 30), "Cliente", null, null, null, null, true);
        when(appointmentRepository.findByProviderAndDate(provider, today)).thenReturn(List.of(existing));
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(any(), any())).thenReturn(false);

        List<String> slots = slotAvailabilityService.getAvailableSlots(10L, today, 100L);

        assertNotNull(slots);
        assertFalse(slots.contains("09:00"));
    }

    @Test
    void getAvailableSlots_WithEmployee_DoesNotExpandBeyondServiceSchedule() {
        LocalDate futureDate = LocalDate.now().plusDays(7);

        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(mockService));

        ScheduleConfig sc = new ScheduleConfig(1L, mockService, futureDate.getDayOfWeek().getValue(), true, LocalTime.of(9,0), LocalTime.of(12,0), 30, 0);
        when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(mockService)).thenReturn(List.of(sc));

        when(employeeRepository.findById(100L)).thenReturn(Optional.of(mockEmployee));

        EmployeeAvailabilityConfig empConfig = new EmployeeAvailabilityConfig(1L, mockEmployee, futureDate.getDayOfWeek().getValue(), true, LocalTime.of(8,0), LocalTime.of(20,0), false, null, null);
        when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(mockEmployee)).thenReturn(List.of(empConfig));

        when(appointmentRepository.findByProviderAndDate(provider, futureDate)).thenReturn(List.of());
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(provider, futureDate)).thenReturn(false);
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployee(provider, futureDate, mockEmployee)).thenReturn(false);
        when(blockRepository.findByProviderAndDate(provider, futureDate)).thenReturn(List.of());

        List<String> slots = slotAvailabilityService.getAvailableSlots(10L, futureDate, 100L);

        assertTrue(slots.contains("09:00"));
        assertTrue(slots.contains("11:30"));
        assertFalse(slots.contains("08:00"));
        assertFalse(slots.contains("12:00"));
    }

    @Test
    void getAvailableSlots_WithEmployeeBreak_RemovesSlotsInsideBreak() {
        LocalDate futureDate = LocalDate.now().plusDays(7);

        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(mockService));

        ScheduleConfig sc = new ScheduleConfig(1L, mockService, futureDate.getDayOfWeek().getValue(), true, LocalTime.of(9,0), LocalTime.of(15,0), 30, 0);
        when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(mockService)).thenReturn(List.of(sc));

        when(employeeRepository.findById(100L)).thenReturn(Optional.of(mockEmployee));

        EmployeeAvailabilityConfig empConfig = new EmployeeAvailabilityConfig(1L, mockEmployee, futureDate.getDayOfWeek().getValue(), true, LocalTime.of(9,0), LocalTime.of(15,0), true, LocalTime.of(12,0), LocalTime.of(13,0));
        when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(mockEmployee)).thenReturn(List.of(empConfig));

        when(appointmentRepository.findByProviderAndDate(provider, futureDate)).thenReturn(List.of());
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(provider, futureDate)).thenReturn(false);
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployee(provider, futureDate, mockEmployee)).thenReturn(false);
        when(blockRepository.findByProviderAndDate(provider, futureDate)).thenReturn(List.of());

        List<String> slots = slotAvailabilityService.getAvailableSlots(10L, futureDate, 100L);

        assertTrue(slots.contains("11:30"));
        assertFalse(slots.contains("12:00"));
        assertFalse(slots.contains("12:30"));
        assertTrue(slots.contains("13:00"));
    }

    @Test
    void createAppointment_NoEmployee_AutoAssignFails_Throws400() {
        LocalDate futureDate = LocalDate.now().plusDays(5);
        LocalTime time = LocalTime.of(10, 0);

        AppointmentCreateDTO dto = new AppointmentCreateDTO(10L, null, futureDate, time, "Client", null, "cli@mail.com", null, null, null, null, null, null, null);

        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(mockService));

        ScheduleConfig sc = new ScheduleConfig(1L, mockService, futureDate.getDayOfWeek().getValue(), true, LocalTime.of(9,0), LocalTime.of(18,0), 30, 0);
        when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(mockService)).thenReturn(List.of(sc));
        
        when(employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true)).thenReturn(List.of(mockEmployee));
        when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(mockEmployee)).thenReturn(List.of());
        lenient().when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(any(), any())).thenReturn(false);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, 
            () -> appointmentService.createAppointment(dto));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("No employee is available"));
    }

    @Test
    void createAppointment_NoEmployee_ValidateSlotWithinSchedule_FailsOutsideHours() {
        LocalDate futureDate = LocalDate.now().plusDays(5);
        LocalTime time = LocalTime.of(22, 0);
        AppointmentCreateDTO dto = new AppointmentCreateDTO(10L, null, futureDate, time, "Client", null, "cli@mail.com", null, null, null, null, null, null, null);

        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(mockService));
        
        ScheduleConfig sc = new ScheduleConfig(1L, mockService, futureDate.getDayOfWeek().getValue(), true, LocalTime.of(9,0), LocalTime.of(18,0), 30, 0);
        when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(mockService)).thenReturn(List.of(sc));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, 
            () -> appointmentService.createAppointment(dto));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("outside the working hours"));
    }

    @Test
    void createAppointment_AutoAssignSucceeds() {
        LocalDate futureDate = LocalDate.now().plusDays(5);
        LocalTime time = LocalTime.of(10, 0);
        AppointmentCreateDTO dto = new AppointmentCreateDTO(10L, null, futureDate, time, "Client", null, "cli@mail.com", null, null, null, null, null, null, null);

        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(mockService));

        ScheduleConfig sc = new ScheduleConfig(1L, mockService, futureDate.getDayOfWeek().getValue(), true, LocalTime.of(9,0), LocalTime.of(18,0), 30, 0);
        when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(mockService)).thenReturn(List.of(sc));
        
        when(employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true)).thenReturn(List.of(mockEmployee));
        EmployeeAvailabilityConfig empConfig = new EmployeeAvailabilityConfig(1L, mockEmployee, futureDate.getDayOfWeek().getValue(), true, LocalTime.of(9,0), LocalTime.of(18,0), false, null, null);
        when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(mockEmployee)).thenReturn(List.of(empConfig));
        
        when(appointmentRepository.existsOverlappingEmployeeSlot(any(), any(), any(), any(), any())).thenReturn(false);
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployee(any(), any(), any())).thenReturn(false);
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(any(), any())).thenReturn(false);
        
        Appointment saved = new Appointment(mockService, provider, mockEmployee, futureDate, time, time.plusMinutes(30), "Client", null, null, null, null, true);
        saved.setId(999L);
        when(appointmentRepository.save(any())).thenReturn(saved);

        AppointmentDTO result = appointmentService.createAppointment(dto);
        assertNotNull(result);
        assertEquals(mockEmployee.getId(), result.employeeId());
    }
}
package ar.uba.fi.ingsoft1.product_example.employee;

import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.catalog.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class EmployeeAvailabilityTest {

    @Mock
    private EmployeeRepository employeeRepository;
    @Mock
    private EmployeeAvailabilityConfigRepository availabilityRepository;
    @Mock
    private AppointmentRepository appointmentRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private CatalogServiceRepository catalogServiceRepository;

    @InjectMocks
    private EmployeeService employeeService;

    private User mockUser;
    private Employee mockEmployee;
    private CatalogService mockCatalogService;

    @BeforeEach
    void setUp() {
        mockUser = new User();
        mockUser.setId(1L);
        mockUser.setUsername("prestador@test.com");

        JwtUserDetails jwtUser = new JwtUserDetails("prestador@test.com", UserRole.ADMIN, "Peluquería", "Prestador de prueba");
        Authentication authentication = mock(Authentication.class);
        when(authentication.getPrincipal()).thenReturn(jwtUser);
        SecurityContext securityContext = mock(SecurityContext.class);
        when(securityContext.getAuthentication()).thenReturn(authentication);
        SecurityContextHolder.setContext(securityContext);

        when(userRepository.findByUsername("prestador@test.com")).thenReturn(Optional.of(mockUser));

        mockEmployee = new Employee();
        mockEmployee.setId(1L);
        mockEmployee.setUser(mockUser);
        mockEmployee.setActive(true);
        mockEmployee.setDeleted(false);

        mockCatalogService = new CatalogService();
        mockCatalogService.setId(1L);
        mockCatalogService.setName("Servicio de Prueba");
        mockCatalogService.setDepositRequired(false);
    }

    @Test
    void definesEmployeeAvailabilityDaysRangesAndBreaks() {
        when(employeeRepository.findByIdAndUserAndDeletedFalse(1L, mockUser)).thenReturn(Optional.of(mockEmployee));

        EmployeeAvailabilityConfig config = new EmployeeAvailabilityConfig(
                1L, mockEmployee, 1, true, LocalTime.of(9, 0), LocalTime.of(18, 0), 0, false, null, null
        );
        when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(mockEmployee)).thenReturn(List.of(config));

        EmployeeAvailabilityConfigDTO update = new EmployeeAvailabilityConfigDTO(
                1L, 1, true, LocalTime.of(10, 0), LocalTime.of(14, 0), 15, false, null, null
        );

        Optional<List<EmployeeAvailabilityConfigDTO>> result = employeeService.updateAvailability(1L, List.of(update));

        assertTrue(result.isPresent());
        verify(availabilityRepository, times(1)).save(any(EmployeeAvailabilityConfig.class));
        assertEquals(LocalTime.of(10, 0), config.getStartTime());
        assertEquals(15, config.getPauseMinutes()); 
    }

    @Test
    void rejectsEndTimeBeforeStartTime() {
        when(employeeRepository.findByIdAndUserAndDeletedFalse(1L, mockUser)).thenReturn(Optional.of(mockEmployee));
        when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(mockEmployee)).thenReturn(List.of());

        EmployeeAvailabilityConfigDTO update = new EmployeeAvailabilityConfigDTO(
                null, 1, true, LocalTime.of(15, 0), LocalTime.of(10, 0), 0, false, null, null
        );

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> {
            employeeService.updateAvailability(1L, List.of(update));
        });

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertTrue(exception.getReason().contains("posterior a la de inicio"));
    }

    @Test
    void updatingScheduleWarnsAboutAppointmentsOutOfRange() {
        when(employeeRepository.findByIdAndUserAndDeletedFalse(1L, mockUser)).thenReturn(Optional.of(mockEmployee));

        EmployeeAvailabilityConfig oldConfig = new EmployeeAvailabilityConfig(
                1L, mockEmployee, 1, true, LocalTime.of(9, 0), LocalTime.of(18, 0), 0, false, null, null
        );
        when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(mockEmployee)).thenReturn(List.of(oldConfig));

        Appointment existingAppt = new Appointment();
        existingAppt.setCatalogService(mockCatalogService);
        existingAppt.setDate(LocalDate.now().plusDays(7)); 
        existingAppt.setStartTime(LocalTime.of(17, 0));
        existingAppt.setEndTime(LocalTime.of(18, 0));
        
        when(appointmentRepository.findFutureAppointmentsForEmployee(any(), any(), any(), any()))
                .thenReturn(List.of(existingAppt));

        EmployeeAvailabilityConfigDTO update = new EmployeeAvailabilityConfigDTO(
                1L, 1, true, LocalTime.of(9, 0), LocalTime.of(14, 0), 0, false, null, null
        );

        Optional<EmployeeAvailabilityImpactDTO> impact = employeeService.getAvailabilityImpact(1L, List.of(update));

        assertTrue(impact.isPresent());
        assertEquals(1, impact.get().affectedFutureAppointments());
        verify(appointmentRepository, never()).delete(any());
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void warnsWhenAppointmentIsOutOfRange() {
        when(employeeRepository.findByIdAndUserAndDeletedFalse(1L, mockUser)).thenReturn(Optional.of(mockEmployee));

        EmployeeAvailabilityConfig oldConfig = new EmployeeAvailabilityConfig(
                2L, mockEmployee, 2, true, LocalTime.of(9, 0), LocalTime.of(18, 0), 0, false, null, null
        );
        when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(mockEmployee)).thenReturn(List.of(oldConfig));

        EmployeeAvailabilityConfigDTO update = new EmployeeAvailabilityConfigDTO(
                2L, 2, false, LocalTime.of(9, 0), LocalTime.of(18, 0), 0, false, null, null
        );

        Appointment appointment = new Appointment();
        appointment.setCatalogService(mockCatalogService);
        appointment.setDate(LocalDate.of(2024, 1, 2)); 
        appointment.setStartTime(LocalTime.of(10, 0));
        appointment.setEndTime(LocalTime.of(11, 0));

        when(appointmentRepository.findFutureAppointmentsForEmployee(any(), any(), any(), any()))
                .thenReturn(List.of(appointment));

        Optional<EmployeeAvailabilityImpactDTO> impact = employeeService.getAvailabilityImpact(1L, List.of(update));

        assertTrue(impact.isPresent());
        assertEquals(1, impact.get().affectedFutureAppointments());
    }
}
package ar.uba.fi.ingsoft1.product_example.employee;

import ar.uba.fi.ingsoft1.product_example.employee.service.EmployeeManagementService;
import ar.uba.fi.ingsoft1.product_example.employee.service.EmployeeImpactService;
import ar.uba.fi.ingsoft1.product_example.employee.factory.EmployeeAvailabilityFactory;
import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.repository.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.repository.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;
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
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeAvailabilityConfigRepository;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.employee.entity.EmployeeAvailabilityConfig;
import ar.uba.fi.ingsoft1.product_example.employee.service.EmployeeAvailabilityService;
import ar.uba.fi.ingsoft1.product_example.employee.dto.EmployeeAvailabilityConfigDTO;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class EmployeeAvailabilityTest {

    @Mock private EmployeeRepository employeeRepository;
    @Mock private EmployeeAvailabilityConfigRepository availabilityRepository;
    @Mock private AppointmentRepository appointmentRepository;
    @Mock private UserRepository userRepository;
    @Mock private CatalogServiceRepository catalogServiceRepository;
    @Mock private EmployeeAvailabilityFactory availabilityFactory;

    @InjectMocks private ar.uba.fi.ingsoft1.product_example.employee.service.EmployeeAvailabilityService availabilityServiceDirect;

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
        lenient().when(authentication.getPrincipal()).thenReturn(jwtUser);
        SecurityContext securityContext = mock(SecurityContext.class);
        lenient().when(securityContext.getAuthentication()).thenReturn(authentication);
        SecurityContextHolder.setContext(securityContext);

        lenient().when(userRepository.findByUsername("prestador@test.com")).thenReturn(Optional.of(mockUser));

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
        EmployeeAvailabilityConfig config = new EmployeeAvailabilityConfig(
                1L, mockEmployee, 1, true, LocalTime.of(9, 0), LocalTime.of(18, 0), false, null, null
        );
        when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(mockEmployee)).thenReturn(List.of(config));

        EmployeeAvailabilityConfigDTO update = new EmployeeAvailabilityConfigDTO(
                1L, 1, true, LocalTime.of(10, 0), LocalTime.of(14, 0), false, null, null
        );

        List<EmployeeAvailabilityConfigDTO> result = availabilityServiceDirect.updateAvailability(mockEmployee, List.of(update));

        assertNotNull(result);
        verify(availabilityRepository, times(1)).save(any(EmployeeAvailabilityConfig.class));
        assertEquals(LocalTime.of(10, 0), config.getStartTime());
        assertEquals(LocalTime.of(14, 0), config.getEndTime());
    }

    @Test
    void rejectsEndTimeBeforeStartTime() {
        when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(mockEmployee)).thenReturn(List.of());

        EmployeeAvailabilityConfigDTO update = new EmployeeAvailabilityConfigDTO(
                null, 1, true, LocalTime.of(15, 0), LocalTime.of(10, 0), false, null, null
        );

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> {
                availabilityServiceDirect.updateAvailability(mockEmployee, List.of(update));
        });

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertTrue(exception.getReason().contains("posterior a la de inicio"));
    }
}
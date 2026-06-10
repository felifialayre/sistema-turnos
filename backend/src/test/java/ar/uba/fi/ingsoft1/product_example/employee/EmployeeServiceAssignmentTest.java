package ar.uba.fi.ingsoft1.product_example.employee;

import ar.uba.fi.ingsoft1.product_example.employee.service.EmployeeManagementService;
import ar.uba.fi.ingsoft1.product_example.employee.service.EmployeeAvailabilityService;
import ar.uba.fi.ingsoft1.product_example.employee.service.EmployeeImpactService;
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
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.employee.entity.EmployeeAvailabilityConfig;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeAvailabilityConfigRepository;
import ar.uba.fi.ingsoft1.product_example.employee.service.EmployeeAvailabilityService;
import ar.uba.fi.ingsoft1.product_example.employee.service.EmployeeImpactService;
import ar.uba.fi.ingsoft1.product_example.employee.dto.EmployeeAssignedServiceDTO;
import ar.uba.fi.ingsoft1.product_example.employee.dto.EmployeeServiceAssignmentDTO;
import ar.uba.fi.ingsoft1.product_example.employee.dto.EmployeeServiceRemovalImpactDTO;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class EmployeeServiceAssignmentTest {

    @Mock private EmployeeRepository employeeRepository;
    @Mock private CatalogServiceRepository catalogServiceRepository;
    @Mock private AppointmentRepository appointmentRepository;
    @Mock private UserRepository userRepository;
    @Mock private EmployeeAvailabilityService availabilityService;
    @Mock private EmployeeImpactService impactService;

    @InjectMocks private EmployeeManagementService employeeService;
    @InjectMocks private EmployeeImpactService impactServiceDirect;

    private User mockUser;
    private Employee mockEmployee;
    private CatalogService mockActiveService;
    private CatalogService mockInactiveService;

    @BeforeEach
    void setUp() {
        mockUser = new User();
        mockUser.setId(1L);
        mockUser.setUsername("gestor@test.com");

        JwtUserDetails jwtUser = new JwtUserDetails("gestor@test.com", UserRole.ADMIN, "Peluquería", "Gestor de prueba");
        Authentication authentication = mock(Authentication.class);
        lenient().when(authentication.getPrincipal()).thenReturn(jwtUser);
        SecurityContext securityContext = mock(SecurityContext.class);
        lenient().when(securityContext.getAuthentication()).thenReturn(authentication);
        SecurityContextHolder.setContext(securityContext);

        lenient().when(userRepository.findByUsername("gestor@test.com")).thenReturn(Optional.of(mockUser));

        mockEmployee = new Employee();
        mockEmployee.setId(10L);
        mockEmployee.setUser(mockUser);
        mockEmployee.setActive(true);
        mockEmployee.setDeleted(false);
        mockEmployee.setAssignedServices(new HashSet<>());

        mockActiveService = new CatalogService();
        mockActiveService.setId(100L);
        mockActiveService.setName("Corte de Pelo");
        mockActiveService.setActive(true);
        mockActiveService.setPrice(BigDecimal.valueOf(1500));

        mockInactiveService = new CatalogService();
        mockInactiveService.setId(200L);
        mockInactiveService.setName("Servicio Descontinuado");
        mockInactiveService.setActive(false);
        mockInactiveService.setPrice(BigDecimal.valueOf(500));
    }

    @Test
    void assignsActiveServicesToEmployee() {
        when(employeeRepository.findByIdAndUserAndDeletedFalse(10L, mockUser))
                .thenReturn(Optional.of(mockEmployee));
        when(catalogServiceRepository.findByIdAndUser(100L, mockUser))
                .thenReturn(Optional.of(mockActiveService));
        when(employeeRepository.save(any(Employee.class))).thenReturn(mockEmployee);

        EmployeeServiceAssignmentDTO assignmentDto = new EmployeeServiceAssignmentDTO(List.of(100L));
        List<EmployeeAssignedServiceDTO> result = employeeService.replaceAssignedServices(mockUser, 10L, assignmentDto);

        assertEquals(1, result.size());
        assertEquals("Corte de Pelo", result.get(0).name());
        verify(employeeRepository, times(1)).save(mockEmployee);
    }

    @Test
    void failsWhenAssigningInactiveServices() {
        when(employeeRepository.findByIdAndUserAndDeletedFalse(10L, mockUser))
                .thenReturn(Optional.of(mockEmployee));
        when(catalogServiceRepository.findByIdAndUser(200L, mockUser))
                .thenReturn(Optional.of(mockInactiveService));

        EmployeeServiceAssignmentDTO assignmentDto = new EmployeeServiceAssignmentDTO(List.of(200L));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> {
            employeeService.replaceAssignedServices(mockUser, 10L, assignmentDto);
        });

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertTrue(exception.getReason().contains("Solo se pueden asignar servicios activos"));
    }

    @Test
    void updatingAssignmentsDoesNotCancelAppointments() {
        mockEmployee.getAssignedServices().add(mockActiveService);
        
        when(employeeRepository.findByIdAndUserAndDeletedFalse(10L, mockUser))
                .thenReturn(Optional.of(mockEmployee));
        
        CatalogService newService = new CatalogService();
        newService.setId(101L);
        newService.setName("Coloración");
        newService.setActive(true);
        newService.setPrice(BigDecimal.valueOf(2500)); 
        
        when(catalogServiceRepository.findByIdAndUser(101L, mockUser))
                .thenReturn(Optional.of(newService));
        when(employeeRepository.save(any(Employee.class))).thenReturn(mockEmployee);

        EmployeeServiceAssignmentDTO assignmentDto = new EmployeeServiceAssignmentDTO(List.of(101L));
        employeeService.replaceAssignedServices(mockUser, 10L, assignmentDto);

        verify(appointmentRepository, never()).delete(any());
        verify(appointmentRepository, never()).deleteAll(any());
        verify(appointmentRepository, never()).save(any());
        verify(appointmentRepository, never()).saveAll(any());
    }

    @Test
    void removingServiceWithFutureAppointmentsReturnsWarning() {
        when(catalogServiceRepository.findByIdAndUser(100L, mockUser))
                .thenReturn(Optional.of(mockActiveService));

        when(appointmentRepository.countFutureAppointmentsForAssignment(
                eq(mockUser), eq(mockEmployee), eq(mockActiveService), any(), any()
        )).thenReturn(3L);

        EmployeeServiceRemovalImpactDTO impact = impactServiceDirect.getServiceRemovalImpact(mockUser, mockEmployee, 100L);
        assertEquals(3L, impact.affectedFutureAppointments());
    }
}
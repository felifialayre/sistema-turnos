package ar.uba.fi.ingsoft1.product_example.employee;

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

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class EmployeeServiceAssignmentTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private CatalogServiceRepository catalogServiceRepository;

    @Mock
    private AppointmentRepository appointmentRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private EmployeeService employeeService;

    private User mockUser;
    private Employee mockEmployee;
    private CatalogService mockActiveService;
    private CatalogService mockInactiveService;

    @BeforeEach
    void setUp() {
        mockUser = new User();
        mockUser.setId(1L);
        mockUser.setUsername("gestor@test.com");

        JwtUserDetails jwtUser = new JwtUserDetails("gestor@test.com", UserRole.ADMIN, "test_category", "Test User");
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
    void testShouldAssignActiveServicesToEmployee() {
        when(employeeRepository.findByIdAndUserAndDeletedFalse(10L, mockUser))
                .thenReturn(Optional.of(mockEmployee));
        when(catalogServiceRepository.findByIdAndUser(100L, mockUser))
                .thenReturn(Optional.of(mockActiveService));
        when(employeeRepository.save(any(Employee.class))).thenReturn(mockEmployee);

        EmployeeServiceAssignmentDTO assignmentDto = new EmployeeServiceAssignmentDTO(List.of(100L));
        Optional<List<EmployeeAssignedServiceDTO>> result = employeeService.replaceAssignedServices(10L, assignmentDto);

        assertTrue(result.isPresent());
        assertEquals(1, result.get().size());
        assertEquals("Corte de Pelo", result.get().get(0).name());
        verify(employeeRepository, times(1)).save(mockEmployee);
    }

    @Test
    void testShouldFailToAssignInactiveServices() {
        when(employeeRepository.findByIdAndUserAndDeletedFalse(10L, mockUser))
                .thenReturn(Optional.of(mockEmployee));
        when(catalogServiceRepository.findByIdAndUser(200L, mockUser))
                .thenReturn(Optional.of(mockInactiveService));

        EmployeeServiceAssignmentDTO assignmentDto = new EmployeeServiceAssignmentDTO(List.of(200L));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> {
            employeeService.replaceAssignedServices(10L, assignmentDto);
        });

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertTrue(exception.getReason().contains("Solo se pueden asignar servicios activos"));
    }

    @Test
    void testUpdatingAssignmentsShouldNotCancelAppointments() {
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
        employeeService.replaceAssignedServices(10L, assignmentDto);

        verify(appointmentRepository, never()).delete(any());
        verify(appointmentRepository, never()).deleteAll(any());
        verify(appointmentRepository, never()).save(any());
        verify(appointmentRepository, never()).saveAll(any());
    }

    @Test
    void testRemovingServiceWithFutureAppointmentsShouldReturnWarning() {
        when(employeeRepository.findByIdAndUserAndDeletedFalse(10L, mockUser))
                .thenReturn(Optional.of(mockEmployee));
        when(catalogServiceRepository.findByIdAndUser(100L, mockUser))
                .thenReturn(Optional.of(mockActiveService));

        when(appointmentRepository.countFutureAppointmentsForAssignment(
                eq(mockUser), eq(mockEmployee), eq(mockActiveService), any(), any()
        )).thenReturn(3L);

        Optional<EmployeeServiceRemovalImpactDTO> impact = employeeService.getServiceRemovalImpact(10L, 100L);

        assertTrue(impact.isPresent());
        assertEquals(3L, impact.get().affectedFutureAppointments());
    }
}
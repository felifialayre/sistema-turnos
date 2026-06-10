package ar.uba.fi.ingsoft1.product_example.employee;

import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.employee.service.EmployeeManagementService;
import ar.uba.fi.ingsoft1.product_example.employee.service.EmployeeAvailabilityService;
import ar.uba.fi.ingsoft1.product_example.employee.service.EmployeeImpactService;
import ar.uba.fi.ingsoft1.product_example.employee.*;
import ar.uba.fi.ingsoft1.product_example.catalog.repository.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.shared.PageResponse;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.repository.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.employee.dto.EmployeeCreateDTO;
import ar.uba.fi.ingsoft1.product_example.employee.dto.EmployeeDTO;
import ar.uba.fi.ingsoft1.product_example.employee.dto.EmployeeSearchDTO;
import ar.uba.fi.ingsoft1.product_example.employee.dto.EmployeeUpdateDTO;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class EmployeeProfileTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private CatalogServiceRepository catalogServiceRepository;

    @Mock
    private EmployeeAvailabilityService availabilityService;

    @Mock
    private EmployeeImpactService impactService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AppointmentRepository appointmentRepository;

    @InjectMocks
    private EmployeeManagementService managementService;

    private Validator validator;
    private User mockUser;
    private Employee mockEmployee;

    @BeforeEach
    void setUp() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            validator = factory.getValidator();
        }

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
        mockEmployee.setName("Carlos");
        mockEmployee.setRole("Peluquero");
        mockEmployee.setEmail("carlos@mail.com");
        mockEmployee.setActive(true);
        mockEmployee.setDeleted(false);
    }

    @Test
    void createsEmployeeSuccessfully() {
        EmployeeCreateDTO dto = new EmployeeCreateDTO("Ana", null, "Masajista", null, "ana@mail.com");

        when(employeeRepository.save(any(Employee.class))).thenAnswer(invocation -> {
            Employee saved = invocation.getArgument(0);
            saved.setId(11L);
            return saved;
        });
        EmployeeDTO result = managementService.createEmployee(mockUser, dto);

        assertNotNull(result);
        assertEquals("Ana", result.name());
        assertEquals("Masajista", result.role());
        assertEquals("ana@mail.com", result.email());
        assertTrue(result.active());
        
        verify(employeeRepository, times(1)).save(any(Employee.class));
    }

    @Test
    void validatesNameAndContact() {
        EmployeeCreateDTO invalidDto = new EmployeeCreateDTO("", null, "Rol", null, "contacto-invalido");
        Set<ConstraintViolation<EmployeeCreateDTO>> violations1 = validator.validate(invalidDto);
        assertFalse(violations1.isEmpty(), "Validation should fail for blank name and invalid contact");

        EmployeeCreateDTO validPhoneDto = new EmployeeCreateDTO("Juan", null, "Rol", "+541112345678", null);
        Set<ConstraintViolation<EmployeeCreateDTO>> violations2 = validator.validate(validPhoneDto);
        assertTrue(violations2.isEmpty(), "Validation should pass with a valid phone number");

        EmployeeCreateDTO validEmailDto = new EmployeeCreateDTO("Juan", null, "Rol", null, "juan@test.com");
        Set<ConstraintViolation<EmployeeCreateDTO>> violations3 = validator.validate(validEmailDto);
        assertTrue(violations3.isEmpty(), "Validation should pass with a valid email");
    }

    @Test
    void deactivatesAndReactivatesEmployee() {
        when(employeeRepository.findByIdAndUserAndDeletedFalse(10L, mockUser))
                .thenReturn(Optional.of(mockEmployee));
        
        when(employeeRepository.save(any(Employee.class))).thenReturn(mockEmployee);

        EmployeeUpdateDTO deactivateDto = new EmployeeUpdateDTO(null, null, null, null, null, false);
        EmployeeDTO deactivatedResult = managementService.updateEmployee(mockUser, 10L, deactivateDto);
        assertNotNull(deactivatedResult);
        assertFalse(deactivatedResult.active());

        assertFalse(mockEmployee.getActive());

        EmployeeUpdateDTO reactivateDto = new EmployeeUpdateDTO(null, null, null, null, null, true);
        EmployeeDTO reactivatedResult = managementService.updateEmployee(mockUser, 10L, reactivateDto);
        assertNotNull(reactivatedResult);
        assertTrue(reactivatedResult.active());
        assertTrue(mockEmployee.getActive());
    }

    @Test
    void logicallyDeletesEmployee() {
        when(employeeRepository.findByIdAndUserAndDeletedFalse(10L, mockUser))
                .thenReturn(Optional.of(mockEmployee));
        managementService.deleteEmployee(mockUser, 10L);

        assertTrue(mockEmployee.getDeleted(), "Employee should be marked as deleted");
        assertFalse(mockEmployee.getActive(), "Deleted employee should be inactive");

        verify(employeeRepository, times(1)).save(mockEmployee);        
    }

    @Test
    void deactivatedAndDeletedEmployeesAreNotListedAsActive() {
        Employee activeEmp = new Employee();
        activeEmp.setId(1L);
        activeEmp.setActive(true);
        activeEmp.setDeleted(false);

        Employee inactiveEmp = new Employee();
        inactiveEmp.setId(2L);
        inactiveEmp.setActive(false);
        inactiveEmp.setDeleted(false);

        Employee deletedEmp = new Employee();
        deletedEmp.setId(3L);
        deletedEmp.setActive(true);
        deletedEmp.setDeleted(true);

        when(employeeRepository.findByUserAndDeletedFalse(mockUser))
                .thenReturn(List.of(activeEmp, inactiveEmp));
        List<EmployeeDTO> result = managementService.getEmployees(mockUser, new EmployeeSearchDTO(Optional.empty(), 0, 10, Optional.empty())).content();

        assertEquals(2, result.size());
        assertTrue(result.get(0).active());
        assertFalse(result.get(1).active());        
    }
}

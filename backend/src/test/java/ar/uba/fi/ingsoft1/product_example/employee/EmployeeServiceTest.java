package ar.uba.fi.ingsoft1.product_example.employee;

import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.catalog.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.shared.PageResponse;
import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EmployeeServiceTest {

    private EmployeeRepository employeeRepository;
    private EmployeeAvailabilityConfigRepository availabilityRepository;
    private CatalogServiceRepository catalogServiceRepository;
    private AppointmentRepository appointmentRepository;
    private UserRepository userRepository;
    private EmployeeService employeeService;

    private static final long ID = 1L;
    private static final String ADMIN_EMAIL = "admin@prestador.com";
    private static final String OTHER_ADMIN_EMAIL = "otro@prestador.com";
    private static final String NAME = "Maria Lopez";
    private static final String ROLE = "Recepcionista";
    private static final String EMAIL = "maria@mail.com";
    private static final String PHONE = "+54 11 1234-5678";

    private User adminUser;
    private User otherAdminUser;

    @BeforeEach
    void setup() {
        employeeRepository = mock(EmployeeRepository.class);
        availabilityRepository = mock(EmployeeAvailabilityConfigRepository.class);
        catalogServiceRepository = mock(CatalogServiceRepository.class);
        appointmentRepository = mock(AppointmentRepository.class);
        userRepository = mock(UserRepository.class);

        adminUser = new User(ADMIN_EMAIL, "password123", UserRole.ADMIN, "Juan", null, "Peluquería");
        adminUser.setId(1L);
        otherAdminUser = new User(OTHER_ADMIN_EMAIL, "password123", UserRole.ADMIN, "Ana", null, "Psicología");
        otherAdminUser.setId(2L);

        when(userRepository.findByUsername(ADMIN_EMAIL)).thenReturn(Optional.of(adminUser));
        when(userRepository.findByUsername(OTHER_ADMIN_EMAIL)).thenReturn(Optional.of(otherAdminUser));

        mockSecurityContext(ADMIN_EMAIL, UserRole.ADMIN, "Peluquería", "Juan");

        employeeService = new EmployeeService(employeeRepository, availabilityRepository, catalogServiceRepository, appointmentRepository, userRepository);
    }

    private void mockSecurityContext(String email, UserRole role, String category, String displayName) {
        JwtUserDetails principal = new JwtUserDetails(email, role, category, displayName);
        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(principal);
        SecurityContext ctx = mock(SecurityContext.class);
        when(ctx.getAuthentication()).thenReturn(auth);
        SecurityContextHolder.setContext(ctx);
    }

    @Test
    void createWritesEmployeeForCurrentUser() {
        var employee = new Employee(NAME, null, ROLE, PHONE, EMAIL, adminUser);
        var saved = new Employee(ID, adminUser, NAME, null, ROLE, PHONE, EMAIL, true);
        when(employeeRepository.save(employee)).thenReturn(saved);

        var result = employeeService.createEmployee(new EmployeeCreateDTO(NAME, null, ROLE, PHONE, EMAIL));

        assertEquals(new EmployeeDTO(ID, NAME, null, ROLE, PHONE, EMAIL, true, false), result);
        verify(employeeRepository).save(employee);
    }

    @Test
    void getEmployeesReturnsCurrentUserEmployees() {
        var employee = new Employee(ID, adminUser, NAME, null, ROLE, PHONE, EMAIL, true);
        when(employeeRepository.findByUserAndDeletedFalse(adminUser)).thenReturn(List.of(employee));

        var result = employeeService.getEmployees(new EmployeeSearchDTO(Optional.empty(), 0, 10, Optional.empty()));

        assertEquals(1, result.content().size());
        assertEquals(NAME, result.content().get(0).name());
        verify(employeeRepository).findByUserAndDeletedFalse(adminUser);
    }

    @Test
    void getEmployeesCanFilterByActive() {
        var employee = new Employee(ID, adminUser, NAME, null, ROLE, PHONE, EMAIL, false);
        when(employeeRepository.findByUserAndActiveAndDeletedFalse(adminUser, false)).thenReturn(List.of(employee));

        var result = employeeService.getEmployees(new EmployeeSearchDTO(Optional.of(false), 0, 10, Optional.empty()));

        assertEquals(1, result.content().size());
        assertFalse(result.content().get(0).active());
        verify(employeeRepository).findByUserAndActiveAndDeletedFalse(adminUser, false);
    }

    @Test
    void getEmployeeByIdReturnsOnlyOwnEmployee() {
        var employee = new Employee(ID, adminUser, NAME, null, ROLE, PHONE, EMAIL, true);
        when(employeeRepository.findByIdAndUserAndDeletedFalse(ID, adminUser)).thenReturn(Optional.of(employee));

        var result = employeeService.getEmployeeById(ID);

        assertTrue(result.isPresent());
        assertEquals(NAME, result.get().name());
        verify(employeeRepository).findByIdAndUserAndDeletedFalse(ID, adminUser);
    }

    @Test
    void getEmployeeByIdReturnsEmptyWhenEmployeeBelongsToAnotherAdmin() {
        when(employeeRepository.findByIdAndUserAndDeletedFalse(ID, adminUser)).thenReturn(Optional.empty());

        assertTrue(employeeService.getEmployeeById(ID).isEmpty());
    }

    @Test
    void deactivateEmployeeMarksItInactive() {
        var employee = new Employee(ID, adminUser, NAME, null, ROLE, PHONE, EMAIL, true);
        when(employeeRepository.findByIdAndUserAndDeletedFalse(ID, adminUser)).thenReturn(Optional.of(employee));
        var saved = new Employee(ID, adminUser, NAME, null, ROLE, PHONE, EMAIL, false);
        when(employeeRepository.save(saved)).thenReturn(saved);

        var result = employeeService.deactivateEmployee(ID);

        assertFalse(result.orElseThrow().active());
        verify(employeeRepository).save(saved);
    }

    @Test
    void reactivateEmployeeMarksItActive() {
        var employee = new Employee(ID, adminUser, NAME, null, ROLE, PHONE, EMAIL, false);
        when(employeeRepository.findByIdAndUserAndDeletedFalse(ID, adminUser)).thenReturn(Optional.of(employee));
        var saved = new Employee(ID, adminUser, NAME, null, ROLE, PHONE, EMAIL, true);
        when(employeeRepository.save(saved)).thenReturn(saved);

        var result = employeeService.activateEmployee(ID);

        assertTrue(result.orElseThrow().active());
        verify(employeeRepository).save(saved);
    }

    @Test
    void updateEmployeeNameRoleAndContact() {
        var employee = new Employee(ID, adminUser, NAME, null, ROLE, PHONE, EMAIL, true);
        when(employeeRepository.findByIdAndUserAndDeletedFalse(ID, adminUser)).thenReturn(Optional.of(employee));
        when(employeeRepository.save(any(Employee.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = employeeService.updateEmployee(ID,
                new EmployeeUpdateDTO("Carlos", null, "Barbero", "1122334455", null, null));

        assertEquals("Carlos", result.orElseThrow().name());
        assertEquals("Barbero", result.orElseThrow().role());
        assertEquals("1122334455", result.orElseThrow().phone());
    }

    @Test
    void deleteEmployeeMarksOnlyOwnEmployeeAsDeleted() {
        var employee = new Employee(ID, adminUser, NAME, null, ROLE, PHONE, EMAIL, true);
        when(employeeRepository.findByIdAndUserAndDeletedFalse(ID, adminUser)).thenReturn(Optional.of(employee));

        employeeService.deleteEmployee(ID);

        assertFalse(employee.getActive());
        assertTrue(employee.getDeleted());
        verify(employeeRepository).save(employee);
        verify(employeeRepository, never()).delete(employee);
    }

    @Test
    void deleteEmployeeThrowsNotFoundWhenEmployeeDoesNotBelongToCurrentUser() {
        when(employeeRepository.findByIdAndUserAndDeletedFalse(ID, adminUser)).thenReturn(Optional.empty());

        var ex = assertThrows(ResponseStatusException.class, () -> employeeService.deleteEmployee(ID));

        assertEquals(404, ex.getStatusCode().value());
    }

    @Test
    void createThrowsUnauthorizedWhenCurrentUserDoesNotExist() {
        when(userRepository.findByUsername(ADMIN_EMAIL)).thenReturn(Optional.empty());

        var ex = assertThrows(ResponseStatusException.class,
                () -> employeeService.createEmployee(new EmployeeCreateDTO(NAME, null, ROLE, PHONE, EMAIL)));

        assertEquals(401, ex.getStatusCode().value());
    }
}

package ar.uba.fi.ingsoft1.product_example.employee;

import ar.uba.fi.ingsoft1.product_example.catalog.repository.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.employee.service.EmployeeManagementService;
import ar.uba.fi.ingsoft1.product_example.employee.service.EmployeeAvailabilityService;
import ar.uba.fi.ingsoft1.product_example.employee.service.EmployeeImpactService;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeAvailabilityConfigRepository;
import ar.uba.fi.ingsoft1.product_example.employee.dto.EmployeeCreateDTO;
import ar.uba.fi.ingsoft1.product_example.employee.dto.EmployeeDTO;
import ar.uba.fi.ingsoft1.product_example.employee.dto.EmployeeSearchDTO;
import ar.uba.fi.ingsoft1.product_example.employee.dto.EmployeeUpdateDTO;
import ar.uba.fi.ingsoft1.product_example.shared.exception.ResourceNotFoundException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EmployeeServiceTest {

    private EmployeeRepository employeeRepository;
    private CatalogServiceRepository catalogServiceRepository;
    private EmployeeAvailabilityService availabilityService;
    private EmployeeImpactService impactService;
    
    private EmployeeManagementService managementService;

    private static final long ID = 1L;
    private static final String ADMIN_EMAIL = "admin@prestador.com";
    private static final String NAME = "Maria Lopez";
    private static final String ROLE = "Recepcionista";
    private static final String EMAIL = "maria@mail.com";
    private static final String PHONE = "+54 11 1234-5678";

    private User adminUser;

    @BeforeEach
    void setup() {
        employeeRepository = mock(EmployeeRepository.class);
        catalogServiceRepository = mock(CatalogServiceRepository.class);
        availabilityService = mock(EmployeeAvailabilityService.class);
        impactService = mock(EmployeeImpactService.class);

        adminUser = new User(ADMIN_EMAIL, "password123", UserRole.ADMIN, "Juan", null, "Peluquería");
        adminUser.setId(1L);

        managementService = new EmployeeManagementService(employeeRepository, catalogServiceRepository, availabilityService, impactService);
    }

    @Test
    void createWritesEmployeeForCurrentUser() {
        var employee = new Employee(NAME, null, ROLE, PHONE, EMAIL, adminUser);
        var saved = new Employee(ID, adminUser, NAME, null, ROLE, PHONE, EMAIL, true);
        when(employeeRepository.save(any(Employee.class))).thenReturn(saved);

        var result = managementService.createEmployee(adminUser, new EmployeeCreateDTO(NAME, null, ROLE, PHONE, EMAIL));

        assertEquals(new EmployeeDTO(ID, NAME, null, ROLE, PHONE, EMAIL, true, false), result);
        verify(employeeRepository).save(any(Employee.class));
    }

    @Test
    void getEmployeesReturnsCurrentUserEmployees() {
        var employee = new Employee(ID, adminUser, NAME, null, ROLE, PHONE, EMAIL, true);
        when(employeeRepository.findByUserAndDeletedFalse(adminUser)).thenReturn(List.of(employee));

        var result = managementService.getEmployees(adminUser, new EmployeeSearchDTO(Optional.empty(), 0, 10, Optional.empty()));

        assertEquals(1, result.content().size());
        assertEquals(NAME, result.content().get(0).name());
    }

    @Test
    void getEmployeeEntityReturnsOnlyOwnEmployee() {
        var employee = new Employee(ID, adminUser, NAME, null, ROLE, PHONE, EMAIL, true);
        when(employeeRepository.findByIdAndUserAndDeletedFalse(ID, adminUser)).thenReturn(Optional.of(employee));

        var result = managementService.getEmployeeEntity(ID, adminUser);

        assertEquals(NAME, result.getName());
    }

    @Test
    void getEmployeeEntityThrowsWhenEmployeeBelongsToAnotherAdmin() {
        when(employeeRepository.findByIdAndUserAndDeletedFalse(ID, adminUser)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> managementService.getEmployeeEntity(ID, adminUser));
    }

    @Test
    void setEmployeeActiveStatusMarksItInactive() {
        var employee = new Employee(ID, adminUser, NAME, null, ROLE, PHONE, EMAIL, true);
        when(employeeRepository.findByIdAndUserAndDeletedFalse(ID, adminUser)).thenReturn(Optional.of(employee));
        when(employeeRepository.save(any(Employee.class))).thenAnswer(i -> i.getArgument(0));

        var result = managementService.setEmployeeActiveStatus(adminUser, ID, false);

        assertFalse(result.active());
    }

    @Test
    void updateEmployeeNameRoleAndContact() {
        var employee = new Employee(ID, adminUser, NAME, null, ROLE, PHONE, EMAIL, true);
        when(employeeRepository.findByIdAndUserAndDeletedFalse(ID, adminUser)).thenReturn(Optional.of(employee));
        when(employeeRepository.save(any(Employee.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = managementService.updateEmployee(adminUser, ID,
                new EmployeeUpdateDTO("Carlos", null, "Barbero", "1122334455", null, null));

        assertEquals("Carlos", result.name());
        assertEquals("Barbero", result.role());
        assertEquals("1122334455", result.phone());
    }

    @Test
    void deleteEmployeeMarksOnlyOwnEmployeeAsDeleted() {
        var employee = new Employee(ID, adminUser, NAME, null, ROLE, PHONE, EMAIL, true);
        when(employeeRepository.findByIdAndUserAndDeletedFalse(ID, adminUser)).thenReturn(Optional.of(employee));

        managementService.deleteEmployee(adminUser, ID);

        assertFalse(employee.getActive());
        assertTrue(employee.getDeleted());
        verify(employeeRepository).save(employee);
        verify(employeeRepository, never()).delete(employee);
    }
}
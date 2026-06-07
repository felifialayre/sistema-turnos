package ar.uba.fi.ingsoft1.product_example.employee.dto;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import ar.uba.fi.ingsoft1.product_example.employee.service.EmployeeManagementService;
import ar.uba.fi.ingsoft1.product_example.employee.service.EmployeeAvailabilityService;
import ar.uba.fi.ingsoft1.product_example.employee.service.EmployeeImpactService;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;

import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.catalog.repository.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.repository.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceActivateProfileTest {

    @Mock private EmployeeRepository employeeRepository;
    @Mock private CatalogServiceRepository catalogServiceRepository;
    @Mock private AppointmentRepository appointmentRepository;
    @Mock private UserRepository userRepository;
    @Mock private EmployeeAvailabilityService availabilityService;
    @Mock private EmployeeImpactService impactService;

    @InjectMocks
    private EmployeeManagementService employeeService;

    private User provider;

    @BeforeEach
    void setUp() {
        provider = new User("prestador@test.com", "hash", UserRole.ADMIN, "Pedro", "G", "Peluquería");
        provider.setId(1L);
    }

    @Test
    void activateProviderProfile_createsDefaultEmployeeForProvider() {
        when(employeeRepository.findFirstByUserAndProviderProfileTrueOrderByIdAsc(provider))
                .thenReturn(Optional.empty());
        when(catalogServiceRepository.findByUserAndActive(provider, true)).thenReturn(List.of());
        when(employeeRepository.save(any(Employee.class))).thenAnswer(i -> {
            Employee e = i.getArgument(0);
            if (e.getId() == null) e.setId(999L);
            return e;
        });

        employeeService.activateProviderProfile(provider);

        ArgumentCaptor<Employee> captor = ArgumentCaptor.forClass(Employee.class);
        verify(employeeRepository).save(captor.capture());
        Employee saved = captor.getValue();
        assertEquals(provider, saved.getUser());
        assertTrue(saved.getProviderProfile());
        assertTrue(saved.getActive());
        assertFalse(Boolean.TRUE.equals(saved.getDeleted()));
        verify(availabilityService).getOrCreateConfigs(any(Employee.class));
    }

    @Test
    void activateProviderProfile_existingProfileGetsReactivated() {
        Employee existing = new Employee("Pedro", null, "Prestador", null, "prestador@test.com", provider);
        existing.setActive(false);
        existing.setDeleted(true);
        existing.setProviderProfile(true);
        existing.setAssignedServices(new HashSet<>());
        existing.setId(42L);

        when(employeeRepository.findFirstByUserAndProviderProfileTrueOrderByIdAsc(provider))
                .thenReturn(Optional.of(existing));
        when(employeeRepository.save(any(Employee.class))).thenAnswer(i -> {
            Employee e = i.getArgument(0);
            if (e.getId() == null) e.setId(999L);
            return e;
        });

        employeeService.activateProviderProfile(provider);

        assertTrue(existing.getActive());
        assertFalse(existing.getDeleted());
        
        verify(availabilityService, never()).getOrCreateConfigs(any());
    }

    @Test
    void activateProviderProfile_throwsRuntimeExceptionWhenRepoFails() {
        when(employeeRepository.findFirstByUserAndProviderProfileTrueOrderByIdAsc(provider))
                .thenThrow(new RuntimeException("DB down"));

        assertThrows(RuntimeException.class, () -> employeeService.activateProviderProfile(provider));
    }
}
package ar.uba.fi.ingsoft1.product_example.employee.service;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.event.CatalogServiceCreatedEvent;
import ar.uba.fi.ingsoft1.product_example.catalog.event.CatalogServiceDeletedEvent;
import ar.uba.fi.ingsoft1.product_example.catalog.repository.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.employee.dto.EmployeeAssignedServiceDTO;
import ar.uba.fi.ingsoft1.product_example.employee.dto.EmployeeDTO;
import ar.uba.fi.ingsoft1.product_example.employee.dto.EmployeeSearchDTO;
import ar.uba.fi.ingsoft1.product_example.employee.dto.EmployeeServiceAssignmentDTO;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.shared.PageResponse;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;

@ExtendWith(MockitoExtension.class)
class EmployeeManagementServiceTest {

    @Mock private EmployeeRepository employeeRepository;
    @Mock private CatalogServiceRepository catalogServiceRepository;
    @Mock private EmployeeAvailabilityService availabilityService;
    @Mock private EmployeeImpactService impactService;

    @InjectMocks private EmployeeManagementService service;

    private User currentUser;

    @BeforeEach
    void setUp() {
        currentUser = new User("prestador@test.com", "pass", UserRole.ADMIN);
        currentUser.setId(1L);
        // La mayoría de los métodos persiste y reusa el resultado; devolvemos el mismo objeto
        // y, como hace la DB, le asignamos un id si todavía no lo tiene (EmployeeDTO.id es long).
        lenient().when(employeeRepository.save(any())).thenAnswer(inv -> {
            Employee e = inv.getArgument(0);
            if (e.getId() == null) {
                e.setId(999L);
            }
            return e;
        });
    }

    private Employee buildEmployee(long id, String name) {
        Employee e = new Employee();
        e.setId(id);
        e.setName(name);
        e.setUser(currentUser);
        e.setActive(true);
        e.setDeleted(false);
        return e;
    }

    private CatalogService buildService(long id, String name, boolean active) {
        CatalogService svc = new CatalogService(name, 30, BigDecimal.valueOf(1000), currentUser);
        svc.setId(id);
        svc.setActive(active);
        return svc;
    }

    @Test
    void getEmployees_withActiveFilter_usesActiveQueryAndPaginates() {
        EmployeeSearchDTO filter = new EmployeeSearchDTO(Optional.of(true), 0, 10, Optional.empty());
        when(employeeRepository.findByUserAndActiveAndDeletedFalse(currentUser, true))
                .thenReturn(List.of(buildEmployee(1L, "Ana"), buildEmployee(2L, "Beto")));

        PageResponse<EmployeeDTO> page = service.getEmployees(currentUser, filter);

        assertEquals(2, page.content().size());
        assertEquals(2, page.totalElements());
    }

    @Test
    void getAssignedServices_returnsServicesSortedByNameIgnoreCase() {
        Employee employee = buildEmployee(7L, "Ana");
        employee.setAssignedServices(new HashSet<>(List.of(
                buildService(1L, "Beta", true),
                buildService(2L, "alfa", true))));
        when(employeeRepository.findByIdAndUserAndDeletedFalse(7L, currentUser)).thenReturn(Optional.of(employee));

        List<EmployeeAssignedServiceDTO> result = service.getAssignedServices(currentUser, 7L);

        assertEquals(List.of("alfa", "Beta"), result.stream().map(EmployeeAssignedServiceDTO::name).toList());
    }

    @Test
    void deleteEmployee_providerProfile_throwsBadRequest() {
        Employee profile = buildEmployee(3L, "Perfil");
        profile.setProviderProfile(true);
        when(employeeRepository.findByIdAndUserAndDeletedFalse(3L, currentUser)).thenReturn(Optional.of(profile));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.deleteEmployee(currentUser, 3L));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(impactService, never()).cancelFutureAppointments(any(), any(), any());
    }

    @Test
    void deleteEmployee_softDeletesAndCancelsFutureAppointments() {
        Employee employee = buildEmployee(4L, "Ana");
        when(employeeRepository.findByIdAndUserAndDeletedFalse(4L, currentUser)).thenReturn(Optional.of(employee));

        service.deleteEmployee(currentUser, 4L);

        verify(impactService).cancelFutureAppointments(currentUser, employee, "empleado eliminado");
        assertFalse(employee.getActive());
        assertTrue(employee.getDeleted());
        verify(employeeRepository).save(employee);
    }

    @Test
    void replaceAssignedServices_invalidService_throwsBadRequest() {
        Employee employee = buildEmployee(5L, "Ana");
        when(employeeRepository.findByIdAndUserAndDeletedFalse(5L, currentUser)).thenReturn(Optional.of(employee));
        when(catalogServiceRepository.findByIdAndUser(99L, currentUser)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.replaceAssignedServices(currentUser, 5L, new EmployeeServiceAssignmentDTO(List.of(99L))));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void replaceAssignedServices_inactiveService_throwsBadRequest() {
        Employee employee = buildEmployee(5L, "Ana");
        when(employeeRepository.findByIdAndUserAndDeletedFalse(5L, currentUser)).thenReturn(Optional.of(employee));
        when(catalogServiceRepository.findByIdAndUser(8L, currentUser)).thenReturn(Optional.of(buildService(8L, "Inactivo", false)));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.replaceAssignedServices(currentUser, 5L, new EmployeeServiceAssignmentDTO(List.of(8L))));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void replaceAssignedServices_validServices_assignsAndReturnsSorted() {
        Employee employee = buildEmployee(5L, "Ana");
        when(employeeRepository.findByIdAndUserAndDeletedFalse(5L, currentUser)).thenReturn(Optional.of(employee));
        when(catalogServiceRepository.findByIdAndUser(1L, currentUser)).thenReturn(Optional.of(buildService(1L, "Beta", true)));
        when(catalogServiceRepository.findByIdAndUser(2L, currentUser)).thenReturn(Optional.of(buildService(2L, "alfa", true)));

        List<EmployeeAssignedServiceDTO> result = service.replaceAssignedServices(
                currentUser, 5L, new EmployeeServiceAssignmentDTO(List.of(1L, 2L)));

        assertEquals(List.of("alfa", "Beta"), result.stream().map(EmployeeAssignedServiceDTO::name).toList());
        assertEquals(2, employee.getAssignedServices().size());
    }

    @Test
    void getProviderProfile_returnsProfileWhenPresentAndNotDeleted() {
        Employee profile = buildEmployee(9L, "Prestador");
        profile.setProviderProfile(true);
        when(employeeRepository.findFirstByUserAndProviderProfileTrueOrderByIdAsc(currentUser)).thenReturn(Optional.of(profile));

        EmployeeDTO dto = service.getProviderProfile(currentUser);

        assertEquals("Prestador", dto.name());
        assertTrue(dto.providerProfile());
    }

    @Test
    void getProviderProfile_notFound_throws404() {
        when(employeeRepository.findFirstByUserAndProviderProfileTrueOrderByIdAsc(currentUser)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.getProviderProfile(currentUser));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void getProviderProfile_deletedProfile_throws404() {
        Employee profile = buildEmployee(9L, "Prestador");
        profile.setProviderProfile(true);
        profile.setDeleted(true);
        when(employeeRepository.findFirstByUserAndProviderProfileTrueOrderByIdAsc(currentUser)).thenReturn(Optional.of(profile));

        assertThrows(ResponseStatusException.class, () -> service.getProviderProfile(currentUser));
    }

    @Test
    void activateProviderProfile_existingProfile_reactivatesWithoutCreatingConfigs() {
        Employee profile = buildEmployee(9L, "Prestador");
        profile.setProviderProfile(true);
        profile.setActive(false);
        profile.setAssignedServices(new HashSet<>(List.of(buildService(1L, "Corte", true))));
        when(employeeRepository.findFirstByUserAndProviderProfileTrueOrderByIdAsc(currentUser)).thenReturn(Optional.of(profile));

        EmployeeDTO dto = service.activateProviderProfile(currentUser);

        assertTrue(dto.active());
        assertTrue(profile.getActive());
        verify(availabilityService, never()).getOrCreateConfigs(any());
    }

    @Test
    void activateProviderProfile_newProfile_createsFromUsernameAndSeedsConfigs() {
        when(employeeRepository.findFirstByUserAndProviderProfileTrueOrderByIdAsc(currentUser)).thenReturn(Optional.empty());
        when(catalogServiceRepository.findByUserAndActive(currentUser, true))
                .thenReturn(List.of(buildService(1L, "Corte", true)));

        EmployeeDTO dto = service.activateProviderProfile(currentUser);

        // currentUser.getNombre() es null => se deriva del username (parte antes de la @).
        assertEquals("prestador", dto.name());
        assertTrue(dto.providerProfile());
        verify(availabilityService, times(1)).getOrCreateConfigs(any());
    }

    @Test
    void deactivateProviderProfile_deactivatesProfile() {
        Employee profile = buildEmployee(9L, "Prestador");
        profile.setProviderProfile(true);
        when(employeeRepository.findFirstByUserAndProviderProfileTrueOrderByIdAsc(currentUser)).thenReturn(Optional.of(profile));

        EmployeeDTO dto = service.deactivateProviderProfile(currentUser);

        assertFalse(dto.active());
        assertFalse(profile.getActive());
    }

    @Test
    void deactivateProviderProfile_notFound_throws404() {
        when(employeeRepository.findFirstByUserAndProviderProfileTrueOrderByIdAsc(currentUser)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.deactivateProviderProfile(currentUser));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void handleCatalogServiceCreated_addsServiceToActiveProviderProfile() {
        Employee profile = buildEmployee(9L, "Prestador");
        profile.setProviderProfile(true);
        CatalogService nuevo = buildService(50L, "Nuevo", true);
        when(employeeRepository.findFirstByUserAndProviderProfileTrueOrderByIdAsc(currentUser)).thenReturn(Optional.of(profile));

        service.handleCatalogServiceCreated(new CatalogServiceCreatedEvent(nuevo, currentUser));

        assertTrue(profile.getAssignedServices().contains(nuevo));
        verify(employeeRepository).save(profile);
    }

    @Test
    void handleCatalogServiceDeleted_removesServiceFromEmployeesOfThatUser() {
        CatalogService borrado = buildService(50L, "Borrado", true);
        Employee employee = buildEmployee(9L, "Ana");
        employee.setAssignedServices(new HashSet<>(List.of(borrado)));
        when(employeeRepository.findAll()).thenReturn(List.of(employee));

        service.handleCatalogServiceDeleted(new CatalogServiceDeletedEvent(borrado, currentUser));

        assertFalse(employee.getAssignedServices().contains(borrado));
        verify(employeeRepository).save(employee);
    }
}

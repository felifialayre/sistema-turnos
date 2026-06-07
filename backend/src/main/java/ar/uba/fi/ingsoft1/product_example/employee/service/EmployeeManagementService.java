package ar.uba.fi.ingsoft1.product_example.employee.service;

import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import org.springframework.context.event.EventListener;
import ar.uba.fi.ingsoft1.product_example.catalog.event.CatalogServiceCreatedEvent;
import ar.uba.fi.ingsoft1.product_example.catalog.event.CatalogServiceDeletedEvent;import ar.uba.fi.ingsoft1.product_example.catalog.repository.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.employee.dto.*;
import ar.uba.fi.ingsoft1.product_example.shared.PageResponse;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional
@RequiredArgsConstructor
public class EmployeeManagementService {

    private final EmployeeRepository employeeRepository;
    private final CatalogServiceRepository catalogServiceRepository;
    private final EmployeeAvailabilityService availabilityService;
    private final EmployeeImpactService impactService;

    public PageResponse<EmployeeDTO> getEmployees(User currentUser, EmployeeSearchDTO filter) {
        List<EmployeeDTO> allItems = filter.active()
                .map(active -> employeeRepository.findByUserAndActiveAndDeletedFalse(currentUser, active))
                .orElseGet(() -> employeeRepository.findByUserAndDeletedFalse(currentUser))
                .stream()
                .map(EmployeeDTO::new)
                .toList();

        int startIdx = filter.page() * filter.size();
        int endIdx = Math.min(startIdx + filter.size(), allItems.size());
        List<EmployeeDTO> pageContent = allItems.subList(startIdx, endIdx);
        return PageResponse.of(pageContent, filter.page(), filter.size(), allItems.size());
    }

    public Employee getEmployeeEntity(Long id, User currentUser) {
        return employeeRepository.findByIdAndUserAndDeletedFalse(id, currentUser)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    public List<EmployeeAssignedServiceDTO> getAssignedServices(User currentUser, Long id) {
        Employee employee = getEmployeeEntity(id, currentUser);
        return employee.getAssignedServices().stream()
                .map(EmployeeAssignedServiceDTO::new)
                .sorted((a, b) -> a.name().compareToIgnoreCase(b.name()))
                .toList();
    }

    public EmployeeDTO createEmployee(User currentUser, EmployeeCreateDTO data) {
        Employee employee = new Employee(data.name(), data.lastName(), data.role(), data.phone(), data.email(), currentUser);
        return new EmployeeDTO(employeeRepository.save(employee));
    }

    public EmployeeDTO updateEmployee(User currentUser, Long id, EmployeeUpdateDTO update) {
        Employee employee = getEmployeeEntity(id, currentUser);
        return new EmployeeDTO(employeeRepository.save(update.applyTo(employee)));
    }

    public void deleteEmployee(User currentUser, Long id) {
        Employee employee = getEmployeeEntity(id, currentUser);
        if (Boolean.TRUE.equals(employee.getProviderProfile())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El perfil del prestador no se puede borrar.");
        }
        impactService.cancelFutureAppointments(currentUser, employee, "empleado eliminado");
        employee.setActive(false);
        employee.setDeleted(true);
        employeeRepository.save(employee);
    }

    public EmployeeDTO setEmployeeActiveStatus(User currentUser, Long id, boolean active) {
        Employee employee = getEmployeeEntity(id, currentUser);
        employee.setActive(active);
        return new EmployeeDTO(employeeRepository.save(employee));
    }

    public List<EmployeeAssignedServiceDTO> replaceAssignedServices(User currentUser, Long id, EmployeeServiceAssignmentDTO data) {
        Employee employee = getEmployeeEntity(id, currentUser);
        Set<CatalogService> services = new HashSet<>();
        for (Long serviceId : data.serviceIds()) {
            CatalogService service = catalogServiceRepository.findByIdAndUser(serviceId, currentUser)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Servicio inválido."));
            if (!Boolean.TRUE.equals(service.getActive())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Solo se pueden asignar servicios activos.");
            }
            services.add(service);
        }
        employee.setAssignedServices(services);
        Employee saved = employeeRepository.save(employee);
        return saved.getAssignedServices().stream()
                .map(EmployeeAssignedServiceDTO::new)
                .sorted((a, b) -> a.name().compareToIgnoreCase(b.name()))
                .toList();
    }

    // --- Logicality of the Provider Profile ---
    public EmployeeDTO getProviderProfile(User currentUser) {
        return employeeRepository.findFirstByUserAndProviderProfileTrueOrderByIdAsc(currentUser)
                .filter(employee -> !Boolean.TRUE.equals(employee.getDeleted()))
                .map(EmployeeDTO::new)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    public EmployeeDTO activateProviderProfile(User currentUser) {
        boolean isNew = employeeRepository.findFirstByUserAndProviderProfileTrueOrderByIdAsc(currentUser).isEmpty();

        Employee employee = employeeRepository.findFirstByUserAndProviderProfileTrueOrderByIdAsc(currentUser)
                .orElseGet(() -> {
                    String providerName = (currentUser.getNombre() != null && !currentUser.getNombre().isBlank()) 
                                        ? currentUser.getNombre().trim() 
                                        : currentUser.getUsername().split("@")[0];
                    Employee created = new Employee(providerName, null, "Prestador", null, currentUser.getUsername(), currentUser);
                    created.setProviderProfile(true);
                    return created;
                });

        employee.setActive(true);
        employee.setDeleted(false);
        if (employee.getAssignedServices().isEmpty()) {
            employee.setAssignedServices(new HashSet<>(catalogServiceRepository.findByUserAndActive(currentUser, true)));
        }

        Employee saved = employeeRepository.save(employee);
        if (isNew) {
            availabilityService.getOrCreateConfigs(saved);
        }
        return new EmployeeDTO(saved);
    }

    public EmployeeDTO deactivateProviderProfile(User currentUser) {
        Employee employee = employeeRepository.findFirstByUserAndProviderProfileTrueOrderByIdAsc(currentUser)
                .filter(e -> !Boolean.TRUE.equals(e.getDeleted()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        employee.setActive(false);
        return new EmployeeDTO(employeeRepository.save(employee));
    }

    @EventListener
    public void handleCatalogServiceCreated(CatalogServiceCreatedEvent event) {
    employeeRepository.findFirstByUserAndProviderProfileTrueOrderByIdAsc(event.getCurrentUser())
            .filter(employee -> Boolean.TRUE.equals(employee.getActive()))
            .filter(employee -> !Boolean.TRUE.equals(employee.getDeleted()))
            .ifPresent(employee -> {
                employee.getAssignedServices().add(event.getCatalogService());
                employeeRepository.save(employee);
            });
    }

    @EventListener
    public void handleCatalogServiceDeleted(CatalogServiceDeletedEvent event) {
        employeeRepository.findAll().stream()
            .filter(e -> e.getUser().getId().equals(event.getCurrentUser().getId()))
            .forEach(employee -> {
                boolean removed = employee.getAssignedServices().removeIf(s -> s.getId().equals(event.getCatalogService().getId()));
                if (removed) {
                    employeeRepository.save(employee);
                }
            });
    }
}
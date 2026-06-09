package ar.uba.fi.ingsoft1.product_example.employee.controller;

import ar.uba.fi.ingsoft1.product_example.employee.dto.*;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.employee.service.*;
import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;
import ar.uba.fi.ingsoft1.product_example.shared.PageResponse;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/employees")
@Validated
@RequiredArgsConstructor
@Tag(name = "Employees")
public class EmployeeRestController {

    private final EmployeeManagementService managementService;
    private final EmployeeAvailabilityService availabilityService;
    private final EmployeeImpactService impactService;
    private final CurrentUserResolver currentUserResolver;

    @GetMapping
    public PageResponse<EmployeeDTO> getEmployees(
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sort) {
        User currentUser = currentUserResolver.getCurrentUser();
        EmployeeSearchDTO filter = new EmployeeSearchDTO(Optional.ofNullable(active), page, size, Optional.ofNullable(sort));
        return managementService.getEmployees(currentUser, filter);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EmployeeDTO createEmployee(@Valid @RequestBody EmployeeCreateDTO data) {
        return managementService.createEmployee(currentUserResolver.getCurrentUser(), data);
    }

    @GetMapping("/{id}")
    public EmployeeDTO getEmployeeById(@PathVariable Long id) {
        return new EmployeeDTO(managementService.getEmployeeEntity(id, currentUserResolver.getCurrentUser()));
    }

    @PatchMapping("/{id}")
    public EmployeeDTO updateEmployee(@PathVariable Long id, @Valid @RequestBody EmployeeUpdateDTO data) {
        return managementService.updateEmployee(currentUserResolver.getCurrentUser(), id, data);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteEmployee(@PathVariable Long id) {
        managementService.deleteEmployee(currentUserResolver.getCurrentUser(), id);
    }

    @PatchMapping("/{id}/activate")
    public EmployeeDTO activateEmployee(@PathVariable Long id) {
        return managementService.setEmployeeActiveStatus(currentUserResolver.getCurrentUser(), id, true);
    }

    @PatchMapping("/{id}/deactivate")
    public EmployeeDTO deactivateEmployee(@PathVariable Long id) {
        return managementService.setEmployeeActiveStatus(currentUserResolver.getCurrentUser(), id, false);
    }

    @GetMapping("/{id}/services")
    public List<EmployeeAssignedServiceDTO> getAssignedServices(@PathVariable Long id) {
        return managementService.getAssignedServices(currentUserResolver.getCurrentUser(), id);
    }

    @PatchMapping("/{id}/services")
    public List<EmployeeAssignedServiceDTO> replaceAssignedServices(@PathVariable Long id, @Valid @RequestBody EmployeeServiceAssignmentDTO data) {
        return managementService.replaceAssignedServices(currentUserResolver.getCurrentUser(), id, data);
    }

    @GetMapping("/{id}/availability")
    public List<EmployeeAvailabilityConfigDTO> getAvailability(@PathVariable Long id) {
        Employee employee = managementService.getEmployeeEntity(id, currentUserResolver.getCurrentUser());
        return availabilityService.getAvailabilityDTOs(employee);
    }

    @PutMapping("/{id}/availability")
    public List<EmployeeAvailabilityConfigDTO> updateAvailability(@PathVariable Long id, @RequestBody List<EmployeeAvailabilityConfigDTO> updates) {
        Employee employee = managementService.getEmployeeEntity(id, currentUserResolver.getCurrentUser());
        return availabilityService.updateAvailability(employee, updates);
    }

    @PostMapping("/{id}/availability/impact")
    public EmployeeAvailabilityImpactDTO getAvailabilityImpact(@PathVariable Long id, @RequestBody List<EmployeeAvailabilityConfigDTO> updates) {
        User currentUser = currentUserResolver.getCurrentUser();
        Employee employee = managementService.getEmployeeEntity(id, currentUser);
        List<EmployeeAvailabilityConfigDTO> currentConfigs = availabilityService.getAvailabilityDTOs(employee);

        Map<Integer, EmployeeAvailabilityConfigDTO> proposedByDay = currentConfigs.stream()
                .collect(Collectors.toMap(EmployeeAvailabilityConfigDTO::dayOfWeek, c -> c));
        updates.forEach(update -> proposedByDay.put(update.dayOfWeek(), update));

        return impactService.getAvailabilityImpact(currentUser, employee, proposedByDay);
    }

    @GetMapping("/{id}/services/{serviceId}/removal-impact")
    public EmployeeServiceRemovalImpactDTO getServiceRemovalImpact(@PathVariable Long id, @PathVariable Long serviceId) {
        User currentUser = currentUserResolver.getCurrentUser();
        Employee employee = managementService.getEmployeeEntity(id, currentUser);
        return impactService.getServiceRemovalImpact(currentUser, employee, serviceId);
    }

    @GetMapping("/{id}/preview-eliminacion")
    public EmployeeDeletePreviewDTO previewEliminarEmpleado(@PathVariable Long id) {
        User currentUser = currentUserResolver.getCurrentUser();
        Employee employee = managementService.getEmployeeEntity(id, currentUser);
        return impactService.previewDelete(currentUser, employee);
    }

    @GetMapping("/{id}/deactivation-impact")
    public EmployeeAvailabilityImpactDTO getDeactivationImpact(@PathVariable Long id) {
        User currentUser = currentUserResolver.getCurrentUser();
        Employee employee = managementService.getEmployeeEntity(id, currentUser);
        return impactService.getDeactivationImpact(currentUser, employee);
    }

    // --- Provider Profile ---

    @GetMapping("/provider-profile")
    public EmployeeDTO getProviderProfile() {
        return managementService.getProviderProfile(currentUserResolver.getCurrentUser());
    }

    @PatchMapping("/provider-profile/activate")
    public EmployeeDTO activateProviderProfile() {
        return managementService.activateProviderProfile(currentUserResolver.getCurrentUser());
    }

    @PatchMapping("/provider-profile/deactivate")
    public EmployeeDTO deactivateProviderProfile() {
        return managementService.deactivateProviderProfile(currentUserResolver.getCurrentUser());
    }
}
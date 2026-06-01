package ar.uba.fi.ingsoft1.product_example.employee;

import ar.uba.fi.ingsoft1.product_example.shared.PageResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/employees")
@Validated
@RequiredArgsConstructor
@Tag(name = "Employees")
class EmployeeRestController {

    private final EmployeeService employeeService;

    @GetMapping
    public PageResponse<EmployeeDTO> getEmployees(
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sort
    ) {
        EmployeeSearchDTO filter = new EmployeeSearchDTO(
                Optional.ofNullable(active),
                page,
                size,
                Optional.ofNullable(sort)
        );
        return employeeService.getEmployees(filter);
    }

    @GetMapping("/provider-profile")
    public ResponseEntity<EmployeeDTO> getProviderProfile() {
        return employeeService.getProviderProfile()
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    @PatchMapping("/provider-profile/activate")
    public EmployeeDTO activateProviderProfile() {
        return employeeService.activateProviderProfile();
    }

    @PatchMapping("/provider-profile/deactivate")
    public ResponseEntity<EmployeeDTO> deactivateProviderProfile() {
        return employeeService.deactivateProviderProfile()
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    @GetMapping("/{id}")
    public ResponseEntity<EmployeeDTO> getEmployeeById(@PathVariable Long id) {
        return employeeService.getEmployeeById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    @GetMapping("/{id}/services")
    public ResponseEntity<List<EmployeeAssignedServiceDTO>> getAssignedServices(@PathVariable Long id) {
        return employeeService.getAssignedServices(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    @GetMapping("/{id}/availability")
    public ResponseEntity<List<EmployeeAvailabilityConfigDTO>> getAvailability(@PathVariable Long id) {
        return employeeService.getAvailability(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    @PutMapping("/{id}/availability")
    public ResponseEntity<List<EmployeeAvailabilityConfigDTO>> updateAvailability(
            @PathVariable Long id,
            @RequestBody List<EmployeeAvailabilityConfigDTO> updates
    ) {
        return employeeService.updateAvailability(id, updates)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    @PostMapping("/{id}/availability/impact")
    public ResponseEntity<EmployeeAvailabilityImpactDTO> getAvailabilityImpact(
            @PathVariable Long id,
            @RequestBody List<EmployeeAvailabilityConfigDTO> updates
    ) {
        return employeeService.getAvailabilityImpact(id, updates)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    @GetMapping("/{id}/services/{serviceId}/removal-impact")
    public ResponseEntity<EmployeeServiceRemovalImpactDTO> getServiceRemovalImpact(
            @PathVariable Long id,
            @PathVariable Long serviceId
    ) {
        return employeeService.getServiceRemovalImpact(id, serviceId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    @PatchMapping("/{id}/services")
    public ResponseEntity<List<EmployeeAssignedServiceDTO>> replaceAssignedServices(
            @PathVariable Long id,
            @Valid @RequestBody EmployeeServiceAssignmentDTO data
    ) {
        return employeeService.replaceAssignedServices(id, data)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EmployeeDTO createEmployee(@Valid @RequestBody EmployeeCreateDTO data) {
        return employeeService.createEmployee(data);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<EmployeeDTO> updateEmployee(
            @PathVariable Long id,
            @Valid @RequestBody EmployeeUpdateDTO data
    ) {
        return employeeService.updateEmployee(id, data)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    @PatchMapping("/{id}/deactivate")
    public ResponseEntity<EmployeeDTO> deactivateEmployee(@PathVariable Long id) {
        return employeeService.deactivateEmployee(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    @PatchMapping("/{id}/activate")
    public ResponseEntity<EmployeeDTO> activateEmployee(@PathVariable Long id) {
        return employeeService.activateEmployee(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    @GetMapping("/{id}/preview-eliminacion")
    public ResponseEntity<EmployeeDeletePreviewDTO> previewEliminarEmpleado(@PathVariable Long id) {
        return ResponseEntity.ok(employeeService.previewEliminarEmpleado(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteEmployee(@PathVariable Long id) {
        employeeService.deleteEmployee(id);
    }

    @GetMapping("/{id}/deactivation-impact")
    public ResponseEntity<EmployeeAvailabilityImpactDTO> getDeactivationImpact(@PathVariable Long id) {
        return employeeService.getDeactivationImpact(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }
}

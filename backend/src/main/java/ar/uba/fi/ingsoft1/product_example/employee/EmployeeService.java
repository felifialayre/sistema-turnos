package ar.uba.fi.ingsoft1.product_example.employee;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
@RequiredArgsConstructor
class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;

    public List<EmployeeDTO> getEmployees(EmployeeSearchDTO filter) {
        User currentUser = getCurrentUser();

        return filter.active()
                .map(active -> employeeRepository.findByUserAndActiveAndDeletedFalse(currentUser, active))
                .orElseGet(() -> employeeRepository.findByUserAndDeletedFalse(currentUser))
                .stream()
                .map(EmployeeDTO::new)
                .toList();
    }

    public Optional<EmployeeDTO> getEmployeeById(Long id) {
        User currentUser = getCurrentUser();
        return employeeRepository.findByIdAndUserAndDeletedFalse(id, currentUser).map(EmployeeDTO::new);
    }

    public Optional<List<EmployeeAssignedServiceDTO>> getAssignedServices(Long id) {
        User currentUser = getCurrentUser();
        return employeeRepository.findByIdAndUserAndDeletedFalse(id, currentUser)
                .map(employee -> employee.getAssignedServices().stream()
                        .map(EmployeeAssignedServiceDTO::new)
                        .sorted((a, b) -> a.name().compareToIgnoreCase(b.name()))
                        .toList());
    }

    public EmployeeDTO createEmployee(EmployeeCreateDTO data) {
        User currentUser = getCurrentUser();
        Employee employee = new Employee(data.name(), data.role(), data.contact(), currentUser);
        return new EmployeeDTO(employeeRepository.save(employee));
    }

    public Optional<EmployeeDTO> updateEmployee(Long id, EmployeeUpdateDTO update) {
        User currentUser = getCurrentUser();

        return employeeRepository.findByIdAndUserAndDeletedFalse(id, currentUser)
                .map(update::applyTo)
                .map(employeeRepository::save)
                .map(EmployeeDTO::new);
    }

    public Optional<EmployeeDTO> deactivateEmployee(Long id) {
        return setEmployeeActive(id, false);
    }

    public Optional<EmployeeDTO> activateEmployee(Long id) {
        return setEmployeeActive(id, true);
    }

    public void deleteEmployee(Long id) {
        User currentUser = getCurrentUser();
        Employee employee = employeeRepository.findByIdAndUserAndDeletedFalse(id, currentUser)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        employee.setActive(false);
        employee.setDeleted(true);
        employeeRepository.save(employee);
    }

    private Optional<EmployeeDTO> setEmployeeActive(Long id, boolean active) {
        User currentUser = getCurrentUser();

        return employeeRepository.findByIdAndUserAndDeletedFalse(id, currentUser)
                .map(employee -> {
                    employee.setActive(active);
                    return employee;
                })
                .map(employeeRepository::save)
                .map(EmployeeDTO::new);
    }

    private User getCurrentUser() {
        JwtUserDetails userDetails = (JwtUserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return userRepository.findByUsername(userDetails.username())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}

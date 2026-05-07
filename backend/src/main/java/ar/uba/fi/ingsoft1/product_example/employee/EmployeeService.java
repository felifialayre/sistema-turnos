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
                .map(active -> employeeRepository.findByUserAndActive(currentUser, active))
                .orElseGet(() -> employeeRepository.findByUser(currentUser))
                .stream()
                .map(EmployeeDTO::new)
                .toList();
    }

    public Optional<EmployeeDTO> getEmployeeById(Long id) {
        User currentUser = getCurrentUser();
        return employeeRepository.findByIdAndUser(id, currentUser).map(EmployeeDTO::new);
    }

    public EmployeeDTO createEmployee(EmployeeCreateDTO data) {
        User currentUser = getCurrentUser();
        Employee employee = new Employee(data.name(), data.role(), data.contact(), currentUser);
        return new EmployeeDTO(employeeRepository.save(employee));
    }

    public Optional<EmployeeDTO> updateEmployee(Long id, EmployeeUpdateDTO update) {
        User currentUser = getCurrentUser();

        return employeeRepository.findByIdAndUser(id, currentUser)
                .map(update::applyTo)
                .map(employeeRepository::save)
                .map(EmployeeDTO::new);
    }

    public void deleteEmployee(Long id) {
        User currentUser = getCurrentUser();
        Employee employee = employeeRepository.findByIdAndUser(id, currentUser)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        employeeRepository.delete(employee);
    }

    private User getCurrentUser() {
        JwtUserDetails userDetails = (JwtUserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return userRepository.findByUsername(userDetails.username())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}

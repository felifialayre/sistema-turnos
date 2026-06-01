package ar.uba.fi.ingsoft1.product_example.employee;

import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentDTO;
import ar.uba.fi.ingsoft1.product_example.catalog.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.shared.PageResponse;
import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final EmployeeAvailabilityConfigRepository availabilityRepository;
    private final CatalogServiceRepository catalogServiceRepository;
    private final AppointmentRepository appointmentRepository;
    private final UserRepository userRepository;

    public PageResponse<EmployeeDTO> getEmployees(EmployeeSearchDTO filter) {
        User currentUser = getCurrentUser();

        List<EmployeeDTO> allItems = filter.active()
                .map(active -> employeeRepository.findByUserAndActiveAndDeletedFalse(currentUser, active))
                .orElseGet(() -> employeeRepository.findByUserAndDeletedFalse(currentUser))
                .stream()
                .map(EmployeeDTO::new)
                .toList();

        long totalElements = allItems.size();
        int startIdx = filter.page() * filter.size();
        int endIdx = Math.min(startIdx + filter.size(), allItems.size());

        List<EmployeeDTO> pageContent = allItems.subList(startIdx, endIdx);
        return PageResponse.of(pageContent, filter.page(), filter.size(), totalElements);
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

    public Optional<List<EmployeeAvailabilityConfigDTO>> getAvailability(Long id) {
        User currentUser = getCurrentUser();
        return employeeRepository.findByIdAndUserAndDeletedFalse(id, currentUser)
                .map(employee -> {
                    List<EmployeeAvailabilityConfig> configs = availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(employee);
                    if (configs.isEmpty()) {
                        configs = createDefaultAvailability(employee);
                    }
                    return configs.stream().map(EmployeeAvailabilityConfigDTO::new).toList();
                });
    }

    public Optional<List<EmployeeAvailabilityConfigDTO>> updateAvailability(
            Long id,
            List<EmployeeAvailabilityConfigDTO> updates
    ) {
        User currentUser = getCurrentUser();
        return employeeRepository.findByIdAndUserAndDeletedFalse(id, currentUser)
                .map(employee -> {
                    List<EmployeeAvailabilityConfig> configs = availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(employee);
                    if (configs.isEmpty()) {
                        configs = createDefaultAvailability(employee);
                    }

                    for (EmployeeAvailabilityConfigDTO update : updates) {
                        validateAvailabilityUpdate(update);
                        configs.stream()
                                .filter(config -> config.getDayOfWeek().equals(update.dayOfWeek()))
                                .findFirst()
                                .ifPresent(config -> {
                                    config.setActive(update.active());
                                    config.setStartTime(update.startTime());
                                    config.setEndTime(update.endTime());
                                    config.setHasBreak(update.hasBreak());
                                    config.setBreakStartTime(update.breakStartTime());
                                    config.setBreakEndTime(update.breakEndTime());
                                    availabilityRepository.save(config);
                                });
                    }

                    return availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(employee)
                            .stream()
                            .map(EmployeeAvailabilityConfigDTO::new)
                            .toList();
                });
    }

    public Optional<EmployeeAvailabilityImpactDTO> getAvailabilityImpact(
            Long id,
            List<EmployeeAvailabilityConfigDTO> updates
    ) {
        User currentUser = getCurrentUser();
        return employeeRepository.findByIdAndUserAndDeletedFalse(id, currentUser)
                .map(employee -> {
                    List<EmployeeAvailabilityConfig> configs = availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(employee);
                    if (configs.isEmpty()) {
                        configs = createDefaultAvailability(employee);
                    }

                    Map<Integer, EmployeeAvailabilityConfigDTO> proposedByDay = configs.stream()
                            .map(EmployeeAvailabilityConfigDTO::new)
                            .collect(Collectors.toMap(EmployeeAvailabilityConfigDTO::dayOfWeek, config -> config));

                    for (EmployeeAvailabilityConfigDTO update : updates) {
                        validateAvailabilityUpdate(update);
                        proposedByDay.put(update.dayOfWeek(), update);
                    }

                    List<AppointmentDTO> affectedAppointments = appointmentRepository.findFutureAppointmentsForEmployee(
                                    currentUser,
                                    employee,
                                    LocalDate.now(),
                                    LocalTime.now()
                            )
                            .stream()
                            .filter(appointment -> isOutsideAvailability(appointment, proposedByDay))
                            .map(AppointmentDTO::from)
                            .toList();

                    return new EmployeeAvailabilityImpactDTO(affectedAppointments.size(), affectedAppointments);
                });
    }

    public Optional<EmployeeServiceRemovalImpactDTO> getServiceRemovalImpact(Long employeeId, Long serviceId) {
        User currentUser = getCurrentUser();
        return employeeRepository.findByIdAndUserAndDeletedFalse(employeeId, currentUser)
                .map(employee -> {
                    CatalogService service = catalogServiceRepository.findByIdAndUser(serviceId, currentUser)
                            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
                    long count = appointmentRepository.countFutureAppointmentsForAssignment(
                            currentUser,
                            employee,
                            service,
                            LocalDate.now(),
                            LocalTime.now()
                    );
                    return new EmployeeServiceRemovalImpactDTO(count);
                });
    }

    public EmployeeDTO createEmployee(EmployeeCreateDTO data) {
        User currentUser = getCurrentUser();
        Employee employee = new Employee(data.name(), data.lastName(), data.role(), data.phone(), data.email(), currentUser);
        return new EmployeeDTO(employeeRepository.save(employee));
    }

    public Optional<EmployeeDTO> getProviderProfile() {
        User currentUser = getCurrentUser();
        return employeeRepository.findFirstByUserAndProviderProfileTrueOrderByIdAsc(currentUser)
                .filter(employee -> !Boolean.TRUE.equals(employee.getDeleted()))
                .map(EmployeeDTO::new);
    }

    public EmployeeDTO activateProviderProfile() {
        User currentUser = getCurrentUser();
        return activateProviderProfile(currentUser);
    }

    public EmployeeDTO activateProviderProfile(User currentUser) {
        boolean isNew = employeeRepository.findFirstByUserAndProviderProfileTrueOrderByIdAsc(currentUser).isEmpty();

        Employee employee = employeeRepository.findFirstByUserAndProviderProfileTrueOrderByIdAsc(currentUser)
                .orElseGet(() -> {
                    Employee created = new Employee(
                            getProviderName(currentUser),
                            null,
                            "Prestador",
                            null,
                            currentUser.getUsername(),
                            currentUser
                    );
                    created.setProviderProfile(true);
                    return created;
                });

        employee.setActive(true);
        employee.setDeleted(false);
        employee.setProviderProfile(true);
        if (employee.getAssignedServices().isEmpty()) {
            employee.setAssignedServices(new HashSet<>(catalogServiceRepository.findByUserAndActive(currentUser, true)));
        }

        Employee saved = employeeRepository.save(employee);

        if (isNew) {
            createDefaultAvailability(saved);
        }

        return new EmployeeDTO(saved);
    }

    public Optional<EmployeeDTO> deactivateProviderProfile() {
        User currentUser = getCurrentUser();
        return employeeRepository.findFirstByUserAndProviderProfileTrueOrderByIdAsc(currentUser)
                .filter(employee -> !Boolean.TRUE.equals(employee.getDeleted()))
                .map(employee -> {
                    employee.setActive(false);
                    return employee;
                })
                .map(employeeRepository::save)
                .map(EmployeeDTO::new);
    }

    public Optional<List<EmployeeAssignedServiceDTO>> replaceAssignedServices(Long id, EmployeeServiceAssignmentDTO data) {
        User currentUser = getCurrentUser();
        return employeeRepository.findByIdAndUserAndDeletedFalse(id, currentUser)
                .map(employee -> {
                    Set<CatalogService> services = getActiveServicesForUser(data.serviceIds(), currentUser);
                    employee.setAssignedServices(services);
                    Employee saved = employeeRepository.save(employee);
                    return saved.getAssignedServices().stream()
                            .map(EmployeeAssignedServiceDTO::new)
                            .sorted((a, b) -> a.name().compareToIgnoreCase(b.name()))
                            .toList();
                });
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


    public EmployeeDeletePreviewDTO previewEliminarEmpleado(Long id) {
        User currentUser = getCurrentUser();
        Employee employee = employeeRepository.findByIdAndUserAndDeletedFalse(id, currentUser)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        int cantidad = appointmentRepository.findFutureAppointmentsForEmployee(
                currentUser, employee, LocalDate.now(), LocalTime.now()
        ).size();
        return new EmployeeDeletePreviewDTO(cantidad);
    }

    public void deleteEmployee(Long id) {
        User currentUser = getCurrentUser();
        Employee employee = employeeRepository.findByIdAndUserAndDeletedFalse(id, currentUser)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (Boolean.TRUE.equals(employee.getProviderProfile())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El perfil del prestador no se puede borrar.");
        }
        List<Appointment> turnosFuturos = appointmentRepository.findFutureAppointmentsForEmployee(
                currentUser, employee, LocalDate.now(), LocalTime.now()
        );
        for (Appointment turno : turnosFuturos) {
            turno.setCancelled(true);
            turno.setCancellationReason("empleado eliminado");
            turno.setCancelledAt(LocalDateTime.now());
            appointmentRepository.save(turno);
        }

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

    private Set<CatalogService> getActiveServicesForUser(List<Long> serviceIds, User currentUser) {
        Set<CatalogService> services = new HashSet<>();
        for (Long serviceId : serviceIds) {
            CatalogService service = catalogServiceRepository.findByIdAndUser(serviceId, currentUser)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Servicio inválido."));
            if (!Boolean.TRUE.equals(service.getActive())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Solo se pueden asignar servicios activos.");
            }
            services.add(service);
        }
        return services;
    }

    private String getProviderName(User currentUser) {
        if (currentUser.getNombre() != null && !currentUser.getNombre().isBlank()) {
            return currentUser.getNombre().trim();
        }
        return currentUser.getUsername().split("@")[0];
    }

    private List<EmployeeAvailabilityConfig> createDefaultAvailability(Employee employee) {
        List<EmployeeAvailabilityConfig> configs = new ArrayList<>();
        for (int i = 1; i <= 7; i++) {
            boolean isWeekend = i == 6 || i == 7;
            EmployeeAvailabilityConfig config = new EmployeeAvailabilityConfig(
                    null,
                    employee,
                    i,
                    !isWeekend,
                    LocalTime.of(9, 0),
                    LocalTime.of(18, 0),
                    false,
                    null,
                    null
            );
            configs.add(availabilityRepository.save(config));
        }
        return configs;
    }

    private void validateAvailabilityUpdate(EmployeeAvailabilityConfigDTO update) {
        if (update.dayOfWeek() == null || update.dayOfWeek() < 1 || update.dayOfWeek() > 7) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El día debe estar entre 1 y 7.");
        }
        if (Boolean.TRUE.equals(update.active())) {
            if (update.startTime() == null || update.endTime() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El horario activo debe tener inicio y fin.");
            }
            if (!update.endTime().isAfter(update.startTime())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La hora de fin debe ser posterior a la de inicio.");
            }
        }
    }

    private boolean isOutsideAvailability(
            Appointment appointment,
            Map<Integer, EmployeeAvailabilityConfigDTO> proposedByDay
    ) {
        int dayOfWeek = appointment.getDate().getDayOfWeek().getValue();
        EmployeeAvailabilityConfigDTO config = proposedByDay.get(dayOfWeek);
        return config == null
                || !Boolean.TRUE.equals(config.active())
                || appointment.getStartTime().isBefore(config.startTime())
                || appointment.getEndTime().isAfter(config.endTime());
    }

    private User getCurrentUser() {
        JwtUserDetails userDetails = (JwtUserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return userRepository.findByUsername(userDetails.username())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    public Optional<EmployeeAvailabilityImpactDTO> getDeactivationImpact(Long id) {
        User currentUser = getCurrentUser();
        return employeeRepository.findByIdAndUserAndDeletedFalse(id, currentUser)
                .map(employee -> {
                    List<AppointmentDTO> affectedAppointments = appointmentRepository.findFutureAppointmentsForEmployee(
                                    currentUser,
                                    employee,
                                    LocalDate.now(),
                                    LocalTime.now()
                            )
                            .stream()
                            .map(AppointmentDTO::from)
                            .toList();
                    return new EmployeeAvailabilityImpactDTO(affectedAppointments.size(), affectedAppointments);
                });
    }
}

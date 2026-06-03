package ar.uba.fi.ingsoft1.product_example.catalog;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.employee.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfigRepository;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleService;
import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.shared.PageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DataIntegrityViolationException;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
@RequiredArgsConstructor
class CatalogServiceService {

    private final CatalogServiceRepository catalogServiceRepository;
    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final ScheduleConfigRepository scheduleConfigRepository;
    private final AppointmentRepository appointmentRepository;
    private final ScheduleService scheduleService;

    public PageResponse<CatalogServiceDTO> getServices(CatalogServiceSearchDTO filter) {
        User currentUser = getCurrentUser();

        List<CatalogServiceDTO> allItems;
        if (currentUser.getRole() == UserRole.ADMIN) {
            allItems = filter.active()
                    .map(active -> catalogServiceRepository.findByUserAndActive(currentUser, active))
                    .orElseGet(() -> catalogServiceRepository.findByUser(currentUser))
                    .stream()
                    .map(CatalogServiceDTO::new)
                    .toList();
        } else {
            allItems = filter.active()
                    .map(catalogServiceRepository::findByActive)
                    .orElseGet(() -> catalogServiceRepository.findByActive(true))
                    .stream()
                    .map(CatalogServiceDTO::new)
                    .toList();
        }

        long totalElements = allItems.size();
        int startIdx = filter.page() * filter.size();
        int endIdx = Math.min(startIdx + filter.size(), allItems.size());

        List<CatalogServiceDTO> pageContent = allItems.subList(startIdx, endIdx);
        return PageResponse.of(pageContent, filter.page(), filter.size(), totalElements);
    }

    public Optional<CatalogServiceDTO> getServiceById(long id) {
        User currentUser = getCurrentUser();

        if (currentUser.getRole() == UserRole.ADMIN) {
            return catalogServiceRepository.findByIdAndUser(id, currentUser).map(CatalogServiceDTO::new);
        }

        return catalogServiceRepository.findByIdAndActive(id, true).map(CatalogServiceDTO::new);
    }

    public CatalogServiceDTO createService(CatalogServiceCreateDTO data) {
        User currentUser = getCurrentUser();

        if (catalogServiceRepository.existsByNameIgnoreCaseAndUser(data.name(), currentUser)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un servicio con ese nombre");
        }

        CatalogService newService = new CatalogService(
                data.name(),
                data.durationMinutes(),
                data.price(),
                currentUser
        );
        boolean depositRequired = Boolean.TRUE.equals(data.depositRequired());
        newService.setDepositRequired(depositRequired);
        if (depositRequired) {
            newService.setDepositPercentage(data.depositPercentage());
            newService.setDepositRefundable(data.depositRefundable());
        }
        if (data.cancellationWindowHours() != null) {
            newService.setCancellationWindowHours(data.cancellationWindowHours());
        }
        CatalogService savedService = catalogServiceRepository.save(newService);
        scheduleService.createDefaultSchedule(savedService);
        assignToActiveProviderProfile(currentUser, savedService);
        return new CatalogServiceDTO(savedService);
    }

    public Optional<CatalogServiceDTO> updateService(Long id, CatalogServiceUpdateDTO update) {
        User currentUser = getCurrentUser();

        return catalogServiceRepository.findByIdAndUser(id, currentUser)
                .map(service -> {
                    if (update.name() != null && !update.name().equalsIgnoreCase(service.getName())) {
                        if (catalogServiceRepository.existsByNameIgnoreCaseAndUser(update.name(), currentUser)) {
                            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un servicio con ese nombre");
                        }
                    }
                    if (Boolean.TRUE.equals(update.depositRequired())
                            && update.depositPercentage() == null
                            && service.getDepositPercentage() == null) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                                "El porcentaje de seña es obligatorio cuando se requiere seña");
                    }
                    return update.applyTo(service);
                })

                .map(catalogServiceRepository::save)
                .map(CatalogServiceDTO::new);
    }

    private User getCurrentUser() {
        JwtUserDetails userDetails = (JwtUserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        String email = userDetails.username();

        return userRepository.findByUsername(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    public void deleteService(Long id) {
        User currentUser = getCurrentUser();
        CatalogService service = catalogServiceRepository.findByIdAndUser(id, currentUser)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        employeeRepository.findAll().stream()
                .filter(e -> e.getUser().getId().equals(currentUser.getId()))
                .forEach(employee -> {
                    boolean removed = employee.getAssignedServices().removeIf(s -> s.getId().equals(service.getId()));
                    if (removed) {
                        employeeRepository.save(employee);
                    }
                });

        scheduleConfigRepository.deleteAll(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(service));
        scheduleConfigRepository.flush();

        List<Appointment> turnosCancelados = appointmentRepository.findByCatalogServiceAndCancelledTrue(service);
        turnosCancelados.forEach(turno -> turno.setCatalogService(null));
        appointmentRepository.saveAll(turnosCancelados);

        try {
            catalogServiceRepository.delete(service);
            catalogServiceRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, 
                "No se puede eliminar este servicio porque ya tiene turnos asociados. Te recomendamos desactivarlo desde la lista.");
        }
    }

    private void assignToActiveProviderProfile(User currentUser, CatalogService service) {
        employeeRepository.findFirstByUserAndProviderProfileTrueOrderByIdAsc(currentUser)
                .filter(employee -> Boolean.TRUE.equals(employee.getActive()))
                .filter(employee -> !Boolean.TRUE.equals(employee.getDeleted()))
                .ifPresent(employee -> {
                    employee.getAssignedServices().add(service);
                    employeeRepository.save(employee);
                });
    }
}
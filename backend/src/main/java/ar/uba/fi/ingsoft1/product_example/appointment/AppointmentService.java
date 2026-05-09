package ar.uba.fi.ingsoft1.product_example.appointment;

import ar.uba.fi.ingsoft1.product_example.catalog.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.employee.Employee;
import ar.uba.fi.ingsoft1.product_example.employee.EmployeeAvailabilityConfig;
import ar.uba.fi.ingsoft1.product_example.employee.EmployeeAvailabilityConfigRepository;
import ar.uba.fi.ingsoft1.product_example.employee.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfig;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfigRepository;
import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
@RequiredArgsConstructor
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final CatalogServiceRepository catalogServiceRepository;
    private final ScheduleConfigRepository scheduleConfigRepository;
    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeAvailabilityConfigRepository availabilityRepository;

    public AppointmentDTO createAppointment(AppointmentCreateDTO dto) {
        User provider = getCurrentUser();

        CatalogService service = catalogServiceRepository.findById(dto.catalogServiceId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found."));

        if (!service.getUser().getId().equals(provider.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only create appointments for your own services.");
        }
        if (!service.getActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Service is not available.");
        }

        if (dto.clientEmail() == null && dto.clientPhone() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Client must have at least an email or phone number.");
        }

        Employee employee = null;
        if (dto.employeeId() != null) {
            employee = employeeRepository.findById(dto.employeeId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found."));
            if (!employee.getUser().getId().equals(provider.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Employee does not belong to your account.");
            }
            if (!employee.getActive() || employee.getDeleted()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Employee is not available.");
            }
            if (employee.getAssignedServices().stream().noneMatch(assigned -> assigned.getId().equals(service.getId()))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Employee is not assigned to this service.");
            }
            validateSlotWithinEmployeeAvailability(employee, dto.date(), dto.startTime(), service.getDurationMinutes());
        } else {
            LocalTime endTime = dto.startTime().plusMinutes(service.getDurationMinutes());
            employee = autoAssignEmployee(provider, service, dto.date(), dto.startTime(), endTime);
        }

        validateSlotWithinSchedule(service, dto.date(), dto.startTime(), service.getDurationMinutes());

        LocalTime endTime = dto.startTime().plusMinutes(service.getDurationMinutes());

        boolean overlaps = employee != null
                ? appointmentRepository.existsOverlappingEmployeeSlot(provider, employee, dto.date(), dto.startTime(), endTime)
                : appointmentRepository.existsOverlappingProviderSlot(provider, dto.date(), dto.startTime(), endTime);

        if (overlaps) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The selected slot is already taken.");
        }

        Appointment appointment = new Appointment(
                service, provider, employee, dto.date(),
                dto.startTime(), endTime,
                dto.clientName(), dto.clientEmail(), dto.clientPhone(),
                dto.internalNote(), true
        );

        return AppointmentDTO.from(appointmentRepository.save(appointment));
    }

    public List<AppointmentDTO> getAppointmentsByDate(LocalDate date) {
        User provider = getCurrentUser();
        return appointmentRepository.findByProviderAndDate(provider, date)
                .stream()
                .map(AppointmentDTO::from)
                .toList();
    }

    public List<AppointmentDTO> getAppointmentsByRange(LocalDate from, LocalDate to) {
        User provider = getCurrentUser();
        return appointmentRepository.findByProviderAndDateBetween(provider, from, to)
                .stream()
                .map(AppointmentDTO::from)
                .toList();
    }


    private Employee autoAssignEmployee(User provider, CatalogService service, LocalDate date, LocalTime startTime, LocalTime endTime) {
        int dayOfWeek = date.getDayOfWeek().getValue();

        List<Employee> candidates = employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true)
                .stream()
                .filter(e -> e.getAssignedServices().stream().anyMatch(s -> s.getId().equals(service.getId())))
                .toList();

        for (Employee candidate : candidates) {
            Optional<EmployeeAvailabilityConfig> configOpt = availabilityRepository
                    .findByEmployeeOrderByDayOfWeekAsc(candidate)
                    .stream()
                    .filter(c -> c.getDayOfWeek().equals(dayOfWeek) && Boolean.TRUE.equals(c.getActive()))
                    .findFirst();

            if (configOpt.isEmpty()) continue;

            EmployeeAvailabilityConfig config = configOpt.get();
            if (startTime.isBefore(config.getStartTime()) || endTime.isAfter(config.getEndTime())) continue;

            boolean overlaps = appointmentRepository.existsOverlappingEmployeeSlot(provider, candidate, date, startTime, endTime);
            if (!overlaps) return candidate;
        }

        return null; 
    }

    private void validateSlotWithinSchedule(CatalogService service, LocalDate date, LocalTime startTime, int durationMinutes) {
        int dayOfWeek = date.getDayOfWeek().getValue();

        List<ScheduleConfig> configs = scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(service);
        ScheduleConfig config = configs.stream()
                .filter(c -> c.getDayOfWeek().equals(dayOfWeek))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "No schedule configured for this day."));

        if (!config.getActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The provider does not work on this day.");
        }

        LocalTime endTime = startTime.plusMinutes(durationMinutes);

        if (startTime.isBefore(config.getStartTime()) || endTime.isAfter(config.getEndTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The slot is outside the working hours.");
        }
    }

    private void validateSlotWithinEmployeeAvailability(
            Employee employee,
            LocalDate date,
            LocalTime startTime,
            int durationMinutes
    ) {
        int dayOfWeek = date.getDayOfWeek().getValue();

        EmployeeAvailabilityConfig config = availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(employee)
                .stream()
                .filter(c -> c.getDayOfWeek().equals(dayOfWeek))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "No employee availability configured for this day."));

        if (!Boolean.TRUE.equals(config.getActive())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Employee is not available on this day.");
        }

        LocalTime endTime = startTime.plusMinutes(durationMinutes);

        if (startTime.isBefore(config.getStartTime()) || endTime.isAfter(config.getEndTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The slot is outside the employee availability.");
        }
    }

    private User getCurrentUser() {
        JwtUserDetails userDetails = (JwtUserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return userRepository.findByUsername(userDetails.username())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}

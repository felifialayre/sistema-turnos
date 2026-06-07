package ar.uba.fi.ingsoft1.product_example.employee.service;

import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.repository.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.employee.dto.EmployeeAvailabilityConfigDTO;
import ar.uba.fi.ingsoft1.product_example.employee.dto.EmployeeAvailabilityConfigDTO;
import ar.uba.fi.ingsoft1.product_example.employee.dto.EmployeeAvailabilityImpactDTO;
import ar.uba.fi.ingsoft1.product_example.employee.dto.EmployeeDeletePreviewDTO;
import ar.uba.fi.ingsoft1.product_example.employee.dto.EmployeeServiceRemovalImpactDTO;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

@Service
@Transactional
@RequiredArgsConstructor
public class EmployeeImpactService {

    private final AppointmentRepository appointmentRepository;
    private final CatalogServiceRepository catalogServiceRepository;

    public EmployeeAvailabilityImpactDTO getAvailabilityImpact(User currentUser, Employee employee, Map<Integer, EmployeeAvailabilityConfigDTO> proposedByDay) {
        List<AppointmentDTO> affectedAppointments = appointmentRepository.findFutureAppointmentsForEmployee(
                        currentUser, employee, LocalDate.now(), LocalTime.now()
                )
                .stream()
                .filter(appointment -> isOutsideAvailability(appointment, proposedByDay))
                .map(AppointmentDTO::from)
                .toList();

        return new EmployeeAvailabilityImpactDTO(affectedAppointments.size(), affectedAppointments);
    }

    public EmployeeServiceRemovalImpactDTO getServiceRemovalImpact(User currentUser, Employee employee, Long serviceId) {
        CatalogService service = catalogServiceRepository.findByIdAndUser(serviceId, currentUser)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        long count = appointmentRepository.countFutureAppointmentsForAssignment(
                currentUser, employee, service, LocalDate.now(), LocalTime.now()
        );
        return new EmployeeServiceRemovalImpactDTO(count);
    }

    public EmployeeDeletePreviewDTO previewDelete(User currentUser, Employee employee) {
        int cantidad = appointmentRepository.findFutureAppointmentsForEmployee(
                currentUser, employee, LocalDate.now(), LocalTime.now()
        ).size();
        return new EmployeeDeletePreviewDTO(cantidad);
    }

    public void cancelFutureAppointments(User currentUser, Employee employee, String reason) {
        List<Appointment> turnosFuturos = appointmentRepository.findFutureAppointmentsForEmployee(
                currentUser, employee, LocalDate.now(), LocalTime.now()
        );
        for (Appointment turno : turnosFuturos) {
            turno.setCancelled(true);
            turno.setCancellationReason(reason);
            turno.setCancelledAt(LocalDateTime.now());
            appointmentRepository.save(turno);
        }
    }

    public EmployeeAvailabilityImpactDTO getDeactivationImpact(User currentUser, Employee employee) {
        List<AppointmentDTO> affectedAppointments = appointmentRepository.findFutureAppointmentsForEmployee(
                        currentUser, employee, LocalDate.now(), LocalTime.now()
                )
                .stream()
                .map(AppointmentDTO::from)
                .toList();
        return new EmployeeAvailabilityImpactDTO(affectedAppointments.size(), affectedAppointments);
    }

    private boolean isOutsideAvailability(Appointment appointment, Map<Integer, EmployeeAvailabilityConfigDTO> proposedByDay) {
        int dayOfWeek = appointment.getDate().getDayOfWeek().getValue();
        EmployeeAvailabilityConfigDTO config = proposedByDay.get(dayOfWeek);
        return config == null
                || !Boolean.TRUE.equals(config.active())
                || appointment.getStartTime().isBefore(config.startTime())
                || appointment.getEndTime().isAfter(config.endTime());
    }
}
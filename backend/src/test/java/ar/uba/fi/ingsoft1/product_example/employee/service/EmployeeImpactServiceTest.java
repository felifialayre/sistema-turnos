package ar.uba.fi.ingsoft1.product_example.employee.service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.repository.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.employee.dto.EmployeeAvailabilityConfigDTO;
import ar.uba.fi.ingsoft1.product_example.employee.dto.EmployeeAvailabilityImpactDTO;
import ar.uba.fi.ingsoft1.product_example.employee.dto.EmployeeDeletePreviewDTO;
import ar.uba.fi.ingsoft1.product_example.employee.dto.EmployeeServiceRemovalImpactDTO;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;

@ExtendWith(MockitoExtension.class)
class EmployeeImpactServiceTest {

    @Mock private AppointmentRepository appointmentRepository;
    @Mock private CatalogServiceRepository catalogServiceRepository;

    @InjectMocks private EmployeeImpactService employeeImpactService;

    private User currentUser;
    private Employee employee;

    @BeforeEach
    void setUp() {
        currentUser = new User("prestador@test.com", "pass", UserRole.ADMIN);
        currentUser.setId(1L);
        employee = new Employee();
        employee.setId(100L);
        employee.setUser(currentUser);
    }

    private Appointment appointmentOn(LocalDate date, LocalTime start, LocalTime end) {
        Appointment a = new Appointment();
        a.setProvider(currentUser);
        a.setEmployee(employee);
        a.setDate(date);
        a.setStartTime(start);
        a.setEndTime(end);
        a.setCancelled(false);
        return a;
    }

    private EmployeeAvailabilityConfigDTO config(int dow, boolean active, LocalTime start, LocalTime end) {
        return new EmployeeAvailabilityConfigDTO(null, dow, active, start, end, false, null, null);
    }

    @Test
    void getAvailabilityImpact_filtersAppointmentsOutsideProposedAvailability() {
        // Cinco días consecutivos => cinco días de la semana distintos, sin colisión en el mapa.
        Appointment inside = appointmentOn(LocalDate.now().plusDays(1), LocalTime.of(10, 0), LocalTime.of(10, 30));
        Appointment noConfig = appointmentOn(LocalDate.now().plusDays(2), LocalTime.of(10, 0), LocalTime.of(10, 30));
        Appointment inactive = appointmentOn(LocalDate.now().plusDays(3), LocalTime.of(10, 0), LocalTime.of(10, 30));
        Appointment beforeStart = appointmentOn(LocalDate.now().plusDays(4), LocalTime.of(10, 0), LocalTime.of(10, 30));
        Appointment afterEnd = appointmentOn(LocalDate.now().plusDays(5), LocalTime.of(10, 0), LocalTime.of(10, 30));

        Map<Integer, EmployeeAvailabilityConfigDTO> proposed = new HashMap<>();
        proposed.put(inside.getDate().getDayOfWeek().getValue(), config(0, true, LocalTime.of(9, 0), LocalTime.of(17, 0)));
        // 'noConfig' no se agrega al mapa -> rama config == null
        proposed.put(inactive.getDate().getDayOfWeek().getValue(), config(0, false, LocalTime.of(9, 0), LocalTime.of(17, 0)));
        proposed.put(beforeStart.getDate().getDayOfWeek().getValue(), config(0, true, LocalTime.of(11, 0), LocalTime.of(17, 0)));
        proposed.put(afterEnd.getDate().getDayOfWeek().getValue(), config(0, true, LocalTime.of(9, 0), LocalTime.of(10, 0)));

        when(appointmentRepository.findFutureAppointmentsForEmployee(eq(currentUser), eq(employee), any(), any()))
                .thenReturn(List.of(inside, noConfig, inactive, beforeStart, afterEnd));

        EmployeeAvailabilityImpactDTO impact = employeeImpactService.getAvailabilityImpact(currentUser, employee, proposed);

        assertEquals(4, impact.affectedFutureAppointments());
        assertEquals(4, impact.appointmentsOutsideAvailability().size());
    }

    @Test
    void getServiceRemovalImpact_returnsCountFromRepository() {
        CatalogService service = new CatalogService();
        service.setId(5L);
        when(catalogServiceRepository.findByIdAndUser(5L, currentUser)).thenReturn(Optional.of(service));
        when(appointmentRepository.countFutureAppointmentsForAssignment(eq(currentUser), eq(employee), eq(service), any(), any()))
                .thenReturn(3L);

        EmployeeServiceRemovalImpactDTO impact = employeeImpactService.getServiceRemovalImpact(currentUser, employee, 5L);

        assertEquals(3L, impact.affectedFutureAppointments());
    }

    @Test
    void getServiceRemovalImpact_serviceNotFound_throws404() {
        when(catalogServiceRepository.findByIdAndUser(99L, currentUser)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> employeeImpactService.getServiceRemovalImpact(currentUser, employee, 99L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void previewDelete_returnsFutureAppointmentCount() {
        when(appointmentRepository.findFutureAppointmentsForEmployee(eq(currentUser), eq(employee), any(), any()))
                .thenReturn(List.of(
                        appointmentOn(LocalDate.now().plusDays(1), LocalTime.of(10, 0), LocalTime.of(10, 30)),
                        appointmentOn(LocalDate.now().plusDays(2), LocalTime.of(11, 0), LocalTime.of(11, 30))));

        EmployeeDeletePreviewDTO preview = employeeImpactService.previewDelete(currentUser, employee);

        assertEquals(2, preview.futureAppointments());
    }

    @Test
    void cancelFutureAppointments_cancelsAndSavesEachFutureAppointment() {
        Appointment a1 = appointmentOn(LocalDate.now().plusDays(1), LocalTime.of(10, 0), LocalTime.of(10, 30));
        Appointment a2 = appointmentOn(LocalDate.now().plusDays(2), LocalTime.of(11, 0), LocalTime.of(11, 30));
        when(appointmentRepository.findFutureAppointmentsForEmployee(eq(currentUser), eq(employee), any(), any()))
                .thenReturn(List.of(a1, a2));

        employeeImpactService.cancelFutureAppointments(currentUser, employee, "empleado dado de baja");

        assertTrue(a1.getCancelled());
        assertTrue(a2.getCancelled());
        assertEquals("empleado dado de baja", a1.getCancellationReason());
        assertEquals("empleado dado de baja", a2.getCancellationReason());
        assertNotNull(a1.getCancelledAt());
        assertNotNull(a2.getCancelledAt());
        verify(appointmentRepository, times(2)).save(any(Appointment.class));
    }

    @Test
    void cancelFutureAppointments_noFutureAppointments_savesNothing() {
        when(appointmentRepository.findFutureAppointmentsForEmployee(eq(currentUser), eq(employee), any(), any()))
                .thenReturn(List.of());

        employeeImpactService.cancelFutureAppointments(currentUser, employee, "motivo");

        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void getDeactivationImpact_mapsAllFutureAppointmentsWithoutFiltering() {
        when(appointmentRepository.findFutureAppointmentsForEmployee(eq(currentUser), eq(employee), any(), any()))
                .thenReturn(List.of(
                        appointmentOn(LocalDate.now().plusDays(1), LocalTime.of(10, 0), LocalTime.of(10, 30)),
                        appointmentOn(LocalDate.now().plusDays(2), LocalTime.of(11, 0), LocalTime.of(11, 30))));

        EmployeeAvailabilityImpactDTO impact = employeeImpactService.getDeactivationImpact(currentUser, employee);

        assertEquals(2, impact.affectedFutureAppointments());
        assertEquals(2, impact.appointmentsOutsideAvailability().size());
    }
}

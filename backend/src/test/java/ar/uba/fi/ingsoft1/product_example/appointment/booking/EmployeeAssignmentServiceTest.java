package ar.uba.fi.ingsoft1.product_example.appointment.booking;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.BlockRepository;
import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.employee.entity.EmployeeAvailabilityConfig;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeAvailabilityConfigRepository;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;

@ExtendWith(MockitoExtension.class)
class EmployeeAssignmentServiceTest {

    @Mock private AppointmentRepository appointmentRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private EmployeeAvailabilityConfigRepository availabilityRepository;
    @Mock private BlockRepository blockRepository;
    @Mock private SlotHoldService slotHoldService;

    @InjectMocks private EmployeeAssignmentService employeeAssignmentService;

    private User provider;
    private CatalogService service;
    private Employee employee;
    private LocalDate date;

    @BeforeEach
    void setUp() {
        provider = new User("prestador@test.com", "pass", UserRole.ADMIN);
        provider.setId(1L);

        service = new CatalogService("Corte", 30, BigDecimal.valueOf(1000), provider);
        service.setId(10L);

        employee = new Employee("Juan", null, "Peluquero", "123", null, provider);
        employee.setId(100L);
        employee.setActive(true);
        employee.setDeleted(false);
        employee.setAssignedServices(new HashSet<>(List.of(service)));

        date = LocalDate.now().plusDays(1);
    }

    /** Deja todo listo para que autoAssignEmployee pueda elegir a {@code employee} en una jornada 09:00-18:00. */
    private void stubAvailableEmployee() {
        int dayOfWeek = date.getDayOfWeek().getValue();
        lenient().when(employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true)).thenReturn(List.of(employee));
        lenient().when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployee(provider, date, employee)).thenReturn(false);
        lenient().when(blockRepository.findByProviderAndDate(provider, date)).thenReturn(List.of());
        lenient().when(appointmentRepository.findByProviderAndDate(provider, date)).thenReturn(List.of());
        lenient().when(appointmentRepository.findByProviderAndDateBetween(eq(provider), any(), any())).thenReturn(List.of());
        lenient().when(slotHoldService.findActiveHolds(provider, date, null)).thenReturn(List.of());
        lenient().when(slotHoldService.filterHoldsByEmployee(any(), any())).thenReturn(List.of());
        lenient().when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(employee))
                .thenReturn(List.of(new EmployeeAvailabilityConfig(
                        1L, employee, dayOfWeek, true, LocalTime.of(9, 0), LocalTime.of(18, 0), false, null, null)));
    }

    @Test
    void hasActiveEmployees_trueWhenRepositoryReturnsEmployees() {
        when(employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true)).thenReturn(List.of(employee));
        assertEquals(true, employeeAssignmentService.hasActiveEmployees(provider));
    }

    @Test
    void hasActiveEmployees_falseWhenNoEmployees() {
        when(employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true)).thenReturn(List.of());
        assertEquals(false, employeeAssignmentService.hasActiveEmployees(provider));
    }

    @Test
    void autoAssignEmployee_returnsAvailableEmployee() {
        stubAvailableEmployee();
        when(appointmentRepository.existsOverlappingEmployeeSlot(provider, employee, date, LocalTime.of(10, 0), LocalTime.of(10, 30)))
                .thenReturn(false);

        Employee assigned = employeeAssignmentService.autoAssignEmployee(
                provider, service, date, LocalTime.of(10, 0), LocalTime.of(10, 30));

        assertSame(employee, assigned);
    }

    @Test
    void autoAssignEmployee_returnsNullWhenEmployeeHasNoAvailabilityConfig() {
        stubAvailableEmployee();
        when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(employee)).thenReturn(List.of());

        Employee assigned = employeeAssignmentService.autoAssignEmployee(
                provider, service, date, LocalTime.of(10, 0), LocalTime.of(10, 30));

        assertNull(assigned);
    }

    @Test
    void autoAssignEmployee_returnsNullWhenSlotOverlapsExistingAppointment() {
        stubAvailableEmployee();
        when(appointmentRepository.existsOverlappingEmployeeSlot(provider, employee, date, LocalTime.of(10, 0), LocalTime.of(10, 30)))
                .thenReturn(true);

        Employee assigned = employeeAssignmentService.autoAssignEmployee(
                provider, service, date, LocalTime.of(10, 0), LocalTime.of(10, 30));

        assertNull(assigned);
    }

    @Test
    void resolveEmployeeForHold_returnsNullWhenNoActiveEmployees() {
        when(employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true)).thenReturn(List.of());

        Employee resolved = employeeAssignmentService.resolveEmployeeForHold(provider, service, date, LocalTime.of(10, 0));

        assertNull(resolved);
    }

    @Test
    void resolveEmployeeForHold_throwsConflictWhenNoSlotAvailable() {
        stubAvailableEmployee();
        when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(employee)).thenReturn(List.of());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> employeeAssignmentService.resolveEmployeeForHold(provider, service, date, LocalTime.of(10, 0)));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void resolveEmployeeForHold_returnsAssignedEmployee() {
        stubAvailableEmployee();
        when(appointmentRepository.existsOverlappingEmployeeSlot(provider, employee, date, LocalTime.of(10, 0), LocalTime.of(10, 30)))
                .thenReturn(false);

        Employee resolved = employeeAssignmentService.resolveEmployeeForHold(provider, service, date, LocalTime.of(10, 0));

        assertSame(employee, resolved);
    }
}

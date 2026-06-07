package ar.uba.fi.ingsoft1.product_example.appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.availability.LocalScheduleService;
import ar.uba.fi.ingsoft1.product_example.appointment.availability.SlotAvailabilityService;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.Block;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.BlockRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.SlotHold;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.SlotHoldRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.SlotHoldService;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.RefundCalculator;
import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.Mock;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.repository.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeAvailabilityConfigRepository;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.employee.entity.EmployeeAvailabilityConfig;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfig;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfigRepository;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceHoldTest {

    @Mock private AppointmentRepository appointmentRepository;
    @Mock private CatalogServiceRepository catalogServiceRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private EmployeeAvailabilityConfigRepository availabilityRepository;
    @Mock private ScheduleConfigRepository scheduleConfigRepository;
    @Mock private UserRepository userRepository;
    @Mock private BlockRepository blockRepository;
    @Mock private SlotHoldRepository slotHoldRepository;
    @Mock private SlotHoldService slotHoldService;
    @Mock private CurrentUserResolver currentUserResolver;

    private AppointmentService appointmentService;
    private SlotAvailabilityService slotAvailabilityService;

    private User provider;
    private CatalogService service;
    private Employee employee;
    private LocalDate date;
    private int dayOfWeek;

    @BeforeEach
    void setUp() {
        slotAvailabilityService = new SlotAvailabilityService(
                appointmentRepository, blockRepository, catalogServiceRepository, scheduleConfigRepository,
                employeeRepository, availabilityRepository, slotHoldService, new LocalScheduleService(),
                currentUserResolver);
        appointmentService = new AppointmentService(
                appointmentRepository, blockRepository,
                catalogServiceRepository, scheduleConfigRepository, userRepository,
                employeeRepository, availabilityRepository, slotHoldRepository, null,
                new LocalScheduleService(), new RefundCalculator(), null, null, slotHoldService,
                currentUserResolver, slotAvailabilityService);

        // Delega en la lógica real de SlotHoldService para mantener semántica de holds activos y filtros.
        lenient().when(slotHoldService.findActiveHolds(any(), any(), any())).thenAnswer(inv -> {
            User p = inv.getArgument(0);
            LocalDate d = inv.getArgument(1);
            String excludeToken = inv.getArgument(2);
            return slotHoldRepository.findByProviderAndDateAndExpiresAtAfter(p, d, LocalDateTime.now())
                    .stream()
                    .filter(h -> excludeToken == null || !excludeToken.equals(h.getToken()))
                    .toList();
        });
        lenient().when(slotHoldService.filterHoldsByEmployee(any(), any())).thenAnswer(inv -> {
            List<SlotHold> holds = inv.getArgument(0);
            Long employeeId = inv.getArgument(1);
            if (holds == null) return List.of();
            return holds.stream()
                    .filter(h -> employeeId == null
                            ? h.getEmployee() == null
                            : h.getEmployee() != null && h.getEmployee().getId().equals(employeeId))
                    .toList();
        });

        date = LocalDate.now().plusDays(3);
        dayOfWeek = date.getDayOfWeek().getValue();

        provider = new User();
        provider.setId(1L);
        // Jornada del local full-week para que estos tests no entren en el control nuevo.
        provider.setDiasAtencion("1,2,3,4,5,6,7");
        provider.setHorariosPorDia(
                "{\"1\":\"00:00-23:59\",\"2\":\"00:00-23:59\",\"3\":\"00:00-23:59\","
              + "\"4\":\"00:00-23:59\",\"5\":\"00:00-23:59\",\"6\":\"00:00-23:59\",\"7\":\"00:00-23:59\"}");

        service = new CatalogService();
        service.setId(10L);
        service.setDurationMinutes(30);
        service.setActive(true);
        service.setUser(provider);

        employee = new Employee();
        employee.setId(100L);
        employee.setUser(provider);
        employee.setActive(true);
        employee.setDeleted(false);
        HashSet<CatalogService> assigned = new HashSet<>();
        assigned.add(service);
        employee.setAssignedServices(assigned);

        lenient().when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(service));
        lenient().when(employeeRepository.findById(100L)).thenReturn(Optional.of(employee));
        lenient().when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(employee))
                .thenReturn(List.of(new EmployeeAvailabilityConfig(
                        1L, employee, dayOfWeek, true, LocalTime.of(9, 0), LocalTime.of(18, 0), false, null, null)));
        lenient().when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(service))
                .thenReturn(List.of(new ScheduleConfig(
                        1L, service, dayOfWeek, true, LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0)));

        lenient().when(currentUserResolver.get()).thenReturn(provider);
    }

    @Test
    void availableSlotsHideSlotHeldByAnotherClient() {
        when(slotHoldRepository.findByProviderAndDateAndExpiresAtAfter(eq(provider), eq(date), any()))
                .thenReturn(List.of(hold("other", LocalTime.of(10, 0), LocalTime.of(10, 30))));

        List<String> slots = appointmentService.getAvailableSlotsForProvider(provider, 10L, date, 100L);

        assertTrue(slots.contains("09:00"));
        assertFalse(slots.contains("10:00"), "A held slot must not be offered to other clients");
    }

    @Test
    void ownHoldStaysAvailableWhenExcludedByToken() {
        when(slotHoldRepository.findByProviderAndDateAndExpiresAtAfter(eq(provider), eq(date), any()))
                .thenReturn(List.of(hold("mine", LocalTime.of(10, 0), LocalTime.of(10, 30))));

        List<String> slots = appointmentService.getAvailableSlotsForProvider(provider, 10L, date, 100L, "mine");

        assertTrue(slots.contains("10:00"), "The client's own held slot stays selectable when going back");
    }

    @Test
    void createPublicAppointmentConsumesValidHold() {
        SlotHold hold = hold("tok", LocalTime.of(10, 0), LocalTime.of(10, 30));
        when(slotHoldRepository.findByToken("tok")).thenReturn(Optional.of(hold));
        when(appointmentRepository.existsOverlappingEmployeeSlot(any(), any(), any(), any(), any()))
                .thenReturn(false);
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(i -> {
            Appointment saved = i.getArgument(0);
            saved.setId(500L);
            return saved;
        });

        AppointmentCreateDTO dto = new AppointmentCreateDTO(
                10L, 100L, date, LocalTime.of(10, 0), "Ana", null, "ana@mail.com", null, null, null, null, null, null, null);

        AppointmentDTO result = appointmentService.createPublicAppointment(provider, dto, "tok");

        assertNotNull(result);
        verify(appointmentRepository).save(any(Appointment.class));
        verify(slotHoldRepository).delete(hold);
    }

    @Test
    void createPublicAppointmentRejectsExpiredHold() {
        SlotHold expired = hold("tok", LocalTime.of(10, 0), LocalTime.of(10, 30));
        expired.setExpiresAt(LocalDateTime.now().minusMinutes(1));
        when(slotHoldRepository.findByToken("tok")).thenReturn(Optional.of(expired));

        AppointmentCreateDTO dto = new AppointmentCreateDTO(
                10L, 100L, date, LocalTime.of(10, 0), "Ana", null, "ana@mail.com", null, null, null, null, null, null, null);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> appointmentService.createPublicAppointment(provider, dto, "tok"));

        assertEquals(HttpStatus.GONE, ex.getStatusCode());
        verify(slotHoldRepository).delete(expired);
        verify(appointmentRepository, never()).save(any());
    }

    private SlotHold hold(String token, LocalTime start, LocalTime end) {
        LocalDateTime now = LocalDateTime.now();
        return new SlotHold(provider, employee, service, date, start, end, token, now.plusMinutes(10), now);
    }
}

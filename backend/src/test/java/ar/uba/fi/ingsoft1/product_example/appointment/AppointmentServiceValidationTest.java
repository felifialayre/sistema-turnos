package ar.uba.fi.ingsoft1.product_example.appointment;

import ar.uba.fi.ingsoft1.product_example.appointment.availability.LocalScheduleService;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.Block;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.BlockRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.AppointmentBookingService;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.EmployeeAssignmentService;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.AppointmentCancellationService;
import ar.uba.fi.ingsoft1.product_example.appointment.query.AppointmentQueryService;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.SlotHoldRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.ClientCancellationCounterService;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.RefundCalculator;
import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.event.CatalogServiceDeletedEvent;
import ar.uba.fi.ingsoft1.product_example.catalog.repository.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.employee.entity.EmployeeAvailabilityConfig;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeAvailabilityConfigRepository;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.event.TransferPendingEvent;
import ar.uba.fi.ingsoft1.product_example.payment.PaymentResultStatus;
import ar.uba.fi.ingsoft1.product_example.payment.dto.PaymentResult;
import ar.uba.fi.ingsoft1.product_example.payment.strategy.PaymentStrategy;
import ar.uba.fi.ingsoft1.product_example.payment.strategy.PaymentStrategyFactory;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfig;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfigRepository;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import org.springframework.context.ApplicationEventPublisher;
import java.util.Optional;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;
import ar.uba.fi.ingsoft1.product_example.user.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceValidationTest {

    @Mock private AppointmentRepository appointmentRepository;
    @Mock private BlockRepository blockRepository;
    @Mock private CatalogServiceRepository catalogServiceRepository;
    @Mock private ScheduleConfigRepository scheduleConfigRepository;
    @Mock private UserRepository userRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private EmployeeAvailabilityConfigRepository availabilityRepository;
    @Mock private SlotHoldRepository slotHoldRepository;
    @Mock private ClientCancellationCounterService cancellationCounterService;
    @Mock private PaymentStrategyFactory paymentStrategyFactory;
    @Mock private ApplicationEventPublisher eventPublisher;
    @Mock private EmployeeAssignmentService employeeAssignmentService;
    @Mock private CurrentUserResolver currentUserResolver;
    @org.mockito.Spy private LocalScheduleService localScheduleService = new LocalScheduleService();
    @org.mockito.Spy private RefundCalculator refundCalculator = new RefundCalculator();

    @InjectMocks private AppointmentCancellationService appointmentService;
    @InjectMocks private AppointmentBookingService bookingService;
    @InjectMocks private AppointmentQueryService queryService;

    private User provider;
    private LocalDate date;

    @BeforeEach
    void setUp() {
        provider = new User();
        provider.setId(1L);
        provider.setUsername("prestador@test.com");
        provider.setRole(UserRole.ADMIN);
        provider.setDiasAtencion("1,2,3,4,5,6,7");
        provider.setHorariosPorDia(
                "{\"1\":\"00:00-23:59\",\"2\":\"00:00-23:59\",\"3\":\"00:00-23:59\","
              + "\"4\":\"00:00-23:59\",\"5\":\"00:00-23:59\",\"6\":\"00:00-23:59\",\"7\":\"00:00-23:59\"}");
        lenient().when(currentUserResolver.getCurrentUser()).thenReturn(provider);

        date = LocalDate.now().plusDays(1);
    }

    // --- helpers -----------------------------------------------------------

    private CatalogService mockService(long id, int durationMinutes) {
        CatalogService svc = new CatalogService();
        svc.setId(id);
        svc.setUser(provider);
        svc.setDurationMinutes(durationMinutes);
        svc.setName("Servicio " + id);
        svc.setActive(true);
        lenient().when(catalogServiceRepository.findById(id)).thenReturn(Optional.of(svc));
        return svc;
    }

    private void mockOpenSchedule(CatalogService service) {
        ScheduleConfig sc = new ScheduleConfig();
        sc.setCatalogService(service);
        sc.setDayOfWeek(date.getDayOfWeek().getValue());
        sc.setStartTime(LocalTime.of(9, 0));
        sc.setEndTime(LocalTime.of(12, 0));
        sc.setActive(true);
        sc.setSlotDurationMinutes(30);
        sc.setPauseMinutes(0);
        lenient().when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(service))
                .thenReturn(List.of(sc));
    }

    private Employee assignedEmployee(long id, CatalogService svc) {
        Employee e = new Employee();
        e.setId(id);
        e.setUser(provider);
        e.setName("Emp" + id);
        e.setActive(true);
        e.setDeleted(false);
        e.setAssignedServices(Set.of(svc));
        when(employeeRepository.findById(id)).thenReturn(Optional.of(e));
        return e;
    }

    private void stubAvailability(Employee emp, boolean active, LocalTime start, LocalTime end,
            boolean hasBreak, LocalTime breakStart, LocalTime breakEnd) {
        when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(emp)).thenReturn(List.of(
                new EmployeeAvailabilityConfig(null, emp, date.getDayOfWeek().getValue(), active, start, end,
                        hasBreak, breakStart, breakEnd)));
    }

    private AppointmentCreateDTO basicDto(Long employeeId, LocalDate d, LocalTime start) {
        return new AppointmentCreateDTO(10L, employeeId, d, start, "Cliente", null, "cli@test.com", null,
                null, null, null, null, null, null);
    }

    private ResponseStatusException createExpectingError(AppointmentCreateDTO dto) {
        return assertThrows(ResponseStatusException.class,
                () -> bookingService.createAppointmentForProvider(provider, dto, false));
    }

    // --- validaciones de createAppointmentForProvider ----------------------

    @Test
    void create_pastDate_throws400() {
        ResponseStatusException ex = createExpectingError(basicDto(null, LocalDate.now().minusDays(1), LocalTime.of(9, 0)));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void create_serviceNotFound_throws404() {
        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.empty());
        ResponseStatusException ex = createExpectingError(basicDto(null, date, LocalTime.of(9, 0)));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void create_serviceOfOtherProvider_throws403() {
        User other = new User();
        other.setId(2L);
        CatalogService svc = new CatalogService();
        svc.setId(10L);
        svc.setUser(other);
        svc.setActive(true);
        svc.setDurationMinutes(30);
        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(svc));
        ResponseStatusException ex = createExpectingError(basicDto(null, date, LocalTime.of(9, 0)));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void create_inactiveService_throws400() {
        CatalogService svc = mockService(10L, 30);
        svc.setActive(false);
        ResponseStatusException ex = createExpectingError(basicDto(null, date, LocalTime.of(9, 0)));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void create_employeeNotFound_throws404() {
        mockService(10L, 30);
        mockOpenSchedule(catalogServiceRepository.findById(10L).get());
        when(employeeRepository.findById(7L)).thenReturn(Optional.empty());
        ResponseStatusException ex = createExpectingError(basicDto(7L, date, LocalTime.of(9, 0)));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void create_employeeOfOtherProvider_throws403() {
        CatalogService svc = mockService(10L, 30);
        mockOpenSchedule(svc);
        User other = new User();
        other.setId(2L);
        Employee emp = new Employee();
        emp.setId(7L);
        emp.setUser(other);
        emp.setActive(true);
        emp.setDeleted(false);
        when(employeeRepository.findById(7L)).thenReturn(Optional.of(emp));
        ResponseStatusException ex = createExpectingError(basicDto(7L, date, LocalTime.of(9, 0)));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void create_inactiveEmployee_throws400() {
        CatalogService svc = mockService(10L, 30);
        mockOpenSchedule(svc);
        Employee emp = new Employee();
        emp.setId(7L);
        emp.setUser(provider);
        emp.setActive(false);
        emp.setDeleted(false);
        when(employeeRepository.findById(7L)).thenReturn(Optional.of(emp));
        ResponseStatusException ex = createExpectingError(basicDto(7L, date, LocalTime.of(9, 0)));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void create_employeeNotAssignedToService_throws400() {
        CatalogService svc = mockService(10L, 30);
        mockOpenSchedule(svc);
        Employee emp = new Employee();
        emp.setId(7L);
        emp.setUser(provider);
        emp.setActive(true);
        emp.setDeleted(false);
        emp.setAssignedServices(Set.of()); // no asignado al servicio
        when(employeeRepository.findById(7L)).thenReturn(Optional.of(emp));
        ResponseStatusException ex = createExpectingError(basicDto(7L, date, LocalTime.of(9, 0)));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void create_dayBlockedForEmployee_throws400() {
        CatalogService svc = mockService(10L, 30);
        mockOpenSchedule(svc);
        Employee emp = assignedEmployee(7L, svc);
        stubAvailability(emp, true, LocalTime.of(9, 0), LocalTime.of(12, 0), false, null, null);
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(provider, date)).thenReturn(false);
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployee(provider, date, emp)).thenReturn(true);
        ResponseStatusException ex = createExpectingError(basicDto(7L, date, LocalTime.of(9, 0)));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void create_slotInBlockedRange_throws400() {
        CatalogService svc = mockService(10L, 30);
        mockOpenSchedule(svc);
        Employee emp = assignedEmployee(7L, svc);
        stubAvailability(emp, true, LocalTime.of(9, 0), LocalTime.of(12, 0), false, null, null);
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(provider, date)).thenReturn(false);
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployee(provider, date, emp)).thenReturn(false);
        when(blockRepository.findByProviderAndDate(provider, date)).thenReturn(List.of(
                new Block(provider, null, date, LocalTime.of(9, 0), LocalTime.of(10, 0), "evento")));
        ResponseStatusException ex = createExpectingError(basicDto(7L, date, LocalTime.of(9, 0)));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void create_noEmployee_providerSlotTaken_throws409() {
        CatalogService svc = mockService(10L, 30);
        mockOpenSchedule(svc);
        when(employeeAssignmentService.autoAssignEmployee(eq(provider), eq(svc), eq(date), eq(LocalTime.of(9, 0)), eq(LocalTime.of(9, 30))))
                .thenReturn(null);
        when(employeeAssignmentService.hasActiveEmployees(provider)).thenReturn(false);
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(provider, date)).thenReturn(false);
        when(blockRepository.findByProviderAndDate(provider, date)).thenReturn(List.of());
        when(appointmentRepository.existsOverlappingProviderSlot(provider, date, LocalTime.of(9, 0), LocalTime.of(9, 30)))
                .thenReturn(true);
        ResponseStatusException ex = createExpectingError(basicDto(null, date, LocalTime.of(9, 0)));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void create_noScheduleConfiguredForThatDay_throws400() {
        CatalogService svc = mockService(10L, 30);
        // schedule para otro día => filter vacío => orElseThrow
        ScheduleConfig sc = new ScheduleConfig();
        sc.setCatalogService(svc);
        sc.setDayOfWeek(date.getDayOfWeek().getValue() % 7 + 1);
        sc.setActive(true);
        sc.setStartTime(LocalTime.of(9, 0));
        sc.setEndTime(LocalTime.of(12, 0));
        when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(svc)).thenReturn(List.of(sc));
        ResponseStatusException ex = createExpectingError(basicDto(null, date, LocalTime.of(9, 0)));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void create_providerDoesNotWorkThatDay_throws400() {
        CatalogService svc = mockService(10L, 30);
        ScheduleConfig sc = new ScheduleConfig();
        sc.setCatalogService(svc);
        sc.setDayOfWeek(date.getDayOfWeek().getValue());
        sc.setActive(false); // configurado pero inactivo
        sc.setStartTime(LocalTime.of(9, 0));
        sc.setEndTime(LocalTime.of(12, 0));
        when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(svc)).thenReturn(List.of(sc));
        ResponseStatusException ex = createExpectingError(basicDto(null, date, LocalTime.of(9, 0)));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void create_noEmployeeAvailabilityForThatDay_throws400() {
        CatalogService svc = mockService(10L, 30);
        mockOpenSchedule(svc);
        Employee emp = assignedEmployee(7L, svc);
        when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(emp)).thenReturn(List.of());
        ResponseStatusException ex = createExpectingError(basicDto(7L, date, LocalTime.of(9, 0)));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void create_employeeNotAvailableThatDay_throws400() {
        CatalogService svc = mockService(10L, 30);
        mockOpenSchedule(svc);
        Employee emp = assignedEmployee(7L, svc);
        stubAvailability(emp, false, LocalTime.of(9, 0), LocalTime.of(12, 0), false, null, null);
        ResponseStatusException ex = createExpectingError(basicDto(7L, date, LocalTime.of(9, 0)));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void create_slotOverlapsEmployeeBreak_throws400() {
        CatalogService svc = mockService(10L, 30);
        mockOpenSchedule(svc);
        Employee emp = assignedEmployee(7L, svc);
        stubAvailability(emp, true, LocalTime.of(9, 0), LocalTime.of(12, 0), true, LocalTime.of(9, 0), LocalTime.of(10, 0));
        ResponseStatusException ex = createExpectingError(basicDto(7L, date, LocalTime.of(9, 0)));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    // --- pago / transferencia en la creación -------------------------------

    @Test
    void create_withTransfer_setsPendingStatusZeroAmountAndNotifies() {
        CatalogService svc = mockService(10L, 30);
        mockOpenSchedule(svc);
        Employee emp = assignedEmployee(7L, svc);
        stubAvailability(emp, true, LocalTime.of(9, 0), LocalTime.of(12, 0), false, null, null);
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(provider, date)).thenReturn(false);
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployee(provider, date, emp)).thenReturn(false);
        when(blockRepository.findByProviderAndDate(provider, date)).thenReturn(List.of());
        when(appointmentRepository.existsOverlappingEmployeeSlot(provider, emp, date, LocalTime.of(9, 0), LocalTime.of(9, 30)))
                .thenReturn(false);
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(i -> i.getArgument(0));

        PaymentStrategy transferStrategy = mock(PaymentStrategy.class);
        when(transferStrategy.process(any(), any(), any()))
                .thenReturn(new PaymentResult(PaymentResultStatus.PENDING, "Transferencia pendiente"));
        when(paymentStrategyFactory.findStrategy("TRANSFER")).thenReturn(Optional.of(transferStrategy));

        AppointmentCreateDTO dto = new AppointmentCreateDTO(10L, 7L, date, LocalTime.of(9, 0), "Cliente", null,
                "cli@test.com", null, null, 999L, null, BigDecimal.valueOf(500), PaymentMethod.TRANSFER, null);

        bookingService.createAppointmentForProvider(provider, dto, false);

        ArgumentCaptor<Appointment> captor = ArgumentCaptor.forClass(Appointment.class);
        verify(appointmentRepository).save(captor.capture());
        Appointment saved = captor.getValue();
        assertEquals(PaymentStatus.PENDING, saved.getPaymentStatus());
        assertEquals(0, saved.getAmountPaid().compareTo(BigDecimal.ZERO));
        verify(eventPublisher).publishEvent(any(TransferPendingEvent.class));
    }

    @Test
    void create_withExplicitPayment_persistsStatusAmountAndMethod() {
        CatalogService svc = mockService(10L, 30);
        mockOpenSchedule(svc);
        Employee emp = assignedEmployee(7L, svc);
        stubAvailability(emp, true, LocalTime.of(9, 0), LocalTime.of(12, 0), false, null, null);
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(provider, date)).thenReturn(false);
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployee(provider, date, emp)).thenReturn(false);
        when(blockRepository.findByProviderAndDate(provider, date)).thenReturn(List.of());
        when(appointmentRepository.existsOverlappingEmployeeSlot(provider, emp, date, LocalTime.of(9, 0), LocalTime.of(9, 30)))
                .thenReturn(false);
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(i -> i.getArgument(0));

        AppointmentCreateDTO dto = new AppointmentCreateDTO(10L, 7L, date, LocalTime.of(9, 0), "Cliente", null,
                "cli@test.com", null, null, null, PaymentStatus.FULL_PAID, BigDecimal.valueOf(1000), PaymentMethod.CASH, null);

        bookingService.createAppointmentForProvider(provider, dto, false);

        ArgumentCaptor<Appointment> captor = ArgumentCaptor.forClass(Appointment.class);
        verify(appointmentRepository).save(captor.capture());
        Appointment saved = captor.getValue();
        assertEquals(PaymentStatus.FULL_PAID, saved.getPaymentStatus());
        assertEquals(0, saved.getAmountPaid().compareTo(BigDecimal.valueOf(1000)));
        assertEquals(PaymentMethod.CASH, saved.getPaymentMethod());
    }

    // --- getById / cancel / rejectTransfer / evento ------------------------

    @Test
    void getById_notFound_throws404() {
        when(appointmentRepository.findById(99L)).thenReturn(Optional.empty());
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> queryService.getById(99L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void cancelAppointment_notFound_throws404() {
        when(appointmentRepository.findById(99L)).thenReturn(Optional.empty());
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> appointmentService.cancelAppointment(99L, true));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void cancelAppointment_pastAppointment_throws400() {
        Appointment appt = new Appointment();
        appt.setProvider(provider);
        appt.setDate(LocalDate.now().minusDays(1));
        appt.setStartTime(LocalTime.of(9, 0));
        appt.setCancelled(false);
        when(appointmentRepository.findById(5L)).thenReturn(Optional.of(appt));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> appointmentService.cancelAppointment(5L, false));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void handleCatalogServiceDeleted_detachesServiceFromCancelledAppointments() {
        CatalogService svc = new CatalogService();
        svc.setId(10L);
        Appointment a1 = new Appointment();
        a1.setCatalogService(svc);
        Appointment a2 = new Appointment();
        a2.setCatalogService(svc);
        when(appointmentRepository.findByCatalogServiceAndCancelledTrue(svc)).thenReturn(List.of(a1, a2));

        appointmentService.handleCatalogServiceDeleted(new CatalogServiceDeletedEvent(svc, provider));

        assertNull(a1.getCatalogService());
        assertNull(a2.getCatalogService());
        verify(appointmentRepository).saveAll(List.of(a1, a2));
    }
}

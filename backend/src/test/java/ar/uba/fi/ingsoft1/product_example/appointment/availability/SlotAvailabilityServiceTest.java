package ar.uba.fi.ingsoft1.product_example.appointment.availability;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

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
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.Block;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.BlockRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.SlotHold;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.SlotHoldRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.SlotHoldService;
import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.repository.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.employee.entity.EmployeeAvailabilityConfig;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeAvailabilityConfigRepository;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfig;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfigRepository;
import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;

@ExtendWith(MockitoExtension.class)
class SlotAvailabilityServiceTest {

    @Mock private AppointmentRepository appointmentRepository;
    @Mock private CatalogServiceRepository catalogServiceRepository;
    @Mock private ScheduleConfigRepository scheduleConfigRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private EmployeeAvailabilityConfigRepository availabilityRepository;
    @Mock private BlockRepository blockRepository;
    @Mock private SlotHoldRepository slotHoldRepository;
    @Mock private SlotHoldService slotHoldService;
    @Mock private CurrentUserResolver currentUserResolver;

    @Spy private LocalScheduleService localScheduleService = new LocalScheduleService();

    @InjectMocks private SlotAvailabilityService slotAvailabilityService;

    private User provider;
    private CatalogService mockService;
    private Employee mockEmployee;

    @BeforeEach
    void setUp() {
        provider = new User("prestador@test.com", "pass", UserRole.ADMIN);
        provider.setId(1L);
        // Jornada del local full-week para que estos tests no entren en el control de horario del local.
        provider.setDiasAtencion("1,2,3,4,5,6,7");
        provider.setHorariosPorDia(
                "{\"1\":\"00:00-23:59\",\"2\":\"00:00-23:59\",\"3\":\"00:00-23:59\","
              + "\"4\":\"00:00-23:59\",\"5\":\"00:00-23:59\",\"6\":\"00:00-23:59\",\"7\":\"00:00-23:59\"}");

        lenient().when(currentUserResolver.getCurrentUser()).thenReturn(provider);

        // El mock de SlotHoldService usa la lógica real sobre el repositorio, para conservar la semántica de holds.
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

        mockService = new CatalogService("Corte", 30, BigDecimal.valueOf(1000), provider);
        mockService.setId(10L);

        mockEmployee = new Employee("Juan", null, "Peluquero", "123", null, provider);
        mockEmployee.setId(100L);
        mockEmployee.setActive(true);
        mockEmployee.setDeleted(false);
        mockEmployee.setAssignedServices(new HashSet<>(List.of(mockService)));
    }

    private CatalogService buildService(long id, int durationMinutes) {
        CatalogService svc = new CatalogService();
        svc.setId(id);
        svc.setUser(provider);
        svc.setDurationMinutes(durationMinutes);
        svc.setName("Servicio " + id);
        svc.setActive(true);
        lenient().when(catalogServiceRepository.findById(id)).thenReturn(Optional.of(svc));
        return svc;
    }

    private ScheduleConfig mockOpenSchedule(CatalogService service, LocalDate date) {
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
        return sc;
    }

    private SlotHold heldAt(LocalDate date, LocalTime start, LocalTime end, String token) {
        LocalDateTime now = LocalDateTime.now();
        return new SlotHold(provider, mockEmployee, mockService, date, start, end, token, now.plusMinutes(10), now);
    }

    @Test
    void getAvailableSlots_ServiceNotFound_Throws404() {
        when(catalogServiceRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
            () -> slotAvailabilityService.getAvailableSlots(99L, LocalDate.now(), null));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void getAvailableSlots_ServiceBelongsToOtherProvider_Throws403() {
        User otherProvider = new User("otro@test.com", "pass", UserRole.ADMIN);
        otherProvider.setId(2L);
        CatalogService otherService = new CatalogService("Otro", 30, BigDecimal.TEN, otherProvider);
        otherService.setId(20L);
        when(catalogServiceRepository.findById(20L)).thenReturn(Optional.of(otherService));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
            () -> slotAvailabilityService.getAvailableSlots(20L, LocalDate.now(), null));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void getAvailableSlots_NoScheduleConfig_ReturnsEmptyList() {
        LocalDate date = LocalDate.now();
        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(mockService));
        when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(mockService)).thenReturn(List.of());

        List<String> slots = slotAvailabilityService.getAvailableSlots(10L, date, null);
        assertTrue(slots.isEmpty());
    }

    @Test
    void getAvailableSlots_WithEmployee_EmployeeForbidden_Throws403() {
        LocalDate date = LocalDate.now();
        User otherProvider = new User("otro@test.com", "pass", UserRole.ADMIN);
        otherProvider.setId(2L);
        Employee otherEmployee = new Employee("Pedro", null, "Rol", "123", null, otherProvider);
        otherEmployee.setId(200L);

        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(mockService));

        ScheduleConfig sc = new ScheduleConfig(1L, mockService, date.getDayOfWeek().getValue(), true, LocalTime.of(9,0), LocalTime.of(18,0), 30, 0);
        when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(mockService)).thenReturn(List.of(sc));
        when(employeeRepository.findById(200L)).thenReturn(Optional.of(otherEmployee));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
            () -> slotAvailabilityService.getAvailableSlots(10L, date, 200L));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void getAvailableSlots_WithEmployee_CalculatesAndFiltersPastSlots() {
        ZoneId zone = ZoneId.of("America/Argentina/Buenos_Aires");
        LocalDate today = ZonedDateTime.now(zone).toLocalDate();

        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(mockService));

        ScheduleConfig sc = new ScheduleConfig(1L, mockService, today.getDayOfWeek().getValue(), true, LocalTime.of(8,0), LocalTime.of(18,0), 30, 0);
        when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(mockService)).thenReturn(List.of(sc));

        when(employeeRepository.findById(100L)).thenReturn(Optional.of(mockEmployee));

        EmployeeAvailabilityConfig empConfig = new EmployeeAvailabilityConfig(1L, mockEmployee, today.getDayOfWeek().getValue(), true, LocalTime.of(8,0), LocalTime.of(20,0), false, null, null);
        when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(mockEmployee)).thenReturn(List.of(empConfig));

        Appointment existing = new Appointment(mockService, provider, mockEmployee, today, LocalTime.of(9, 0), LocalTime.of(9, 30), "Cliente", null, null, null, null, true);
        when(appointmentRepository.findByProviderAndDate(provider, today)).thenReturn(List.of(existing));
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(any(), any())).thenReturn(false);

        List<String> slots = slotAvailabilityService.getAvailableSlots(10L, today, 100L);

        assertNotNull(slots);
        assertFalse(slots.contains("09:00"));
    }

    @Test
    void getAvailableSlots_WithEmployee_DoesNotExpandBeyondServiceSchedule() {
        LocalDate futureDate = LocalDate.now().plusDays(7);

        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(mockService));

        ScheduleConfig sc = new ScheduleConfig(1L, mockService, futureDate.getDayOfWeek().getValue(), true, LocalTime.of(9,0), LocalTime.of(12,0), 30, 0);
        when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(mockService)).thenReturn(List.of(sc));

        when(employeeRepository.findById(100L)).thenReturn(Optional.of(mockEmployee));

        EmployeeAvailabilityConfig empConfig = new EmployeeAvailabilityConfig(1L, mockEmployee, futureDate.getDayOfWeek().getValue(), true, LocalTime.of(8,0), LocalTime.of(20,0), false, null, null);
        when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(mockEmployee)).thenReturn(List.of(empConfig));

        when(appointmentRepository.findByProviderAndDate(provider, futureDate)).thenReturn(List.of());
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(provider, futureDate)).thenReturn(false);
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployee(provider, futureDate, mockEmployee)).thenReturn(false);
        when(blockRepository.findByProviderAndDate(provider, futureDate)).thenReturn(List.of());

        List<String> slots = slotAvailabilityService.getAvailableSlots(10L, futureDate, 100L);

        assertTrue(slots.contains("09:00"));
        assertTrue(slots.contains("11:30"));
        assertFalse(slots.contains("08:00"));
        assertFalse(slots.contains("12:00"));
    }

    @Test
    void getAvailableSlots_WithEmployeeBreak_RemovesSlotsInsideBreak() {
        LocalDate futureDate = LocalDate.now().plusDays(7);

        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(mockService));

        ScheduleConfig sc = new ScheduleConfig(1L, mockService, futureDate.getDayOfWeek().getValue(), true, LocalTime.of(9,0), LocalTime.of(15,0), 30, 0);
        when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(mockService)).thenReturn(List.of(sc));

        when(employeeRepository.findById(100L)).thenReturn(Optional.of(mockEmployee));

        EmployeeAvailabilityConfig empConfig = new EmployeeAvailabilityConfig(1L, mockEmployee, futureDate.getDayOfWeek().getValue(), true, LocalTime.of(9,0), LocalTime.of(15,0), true, LocalTime.of(12,0), LocalTime.of(13,0));
        when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(mockEmployee)).thenReturn(List.of(empConfig));

        when(appointmentRepository.findByProviderAndDate(provider, futureDate)).thenReturn(List.of());
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(provider, futureDate)).thenReturn(false);
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployee(provider, futureDate, mockEmployee)).thenReturn(false);
        when(blockRepository.findByProviderAndDate(provider, futureDate)).thenReturn(List.of());

        List<String> slots = slotAvailabilityService.getAvailableSlots(10L, futureDate, 100L);

        assertTrue(slots.contains("11:30"));
        assertFalse(slots.contains("12:00"));
        assertFalse(slots.contains("12:30"));
        assertTrue(slots.contains("13:00"));
    }

    @Test
    void getAvailableSlotsForProvider_globallyBlockedDayReturnsEmpty() {
        LocalDate date = LocalDate.now().plusDays(1);
        CatalogService svc = buildService(10L, 30);
        mockOpenSchedule(svc, date);
        lenient().when(slotHoldRepository.findByProviderAndDateAndExpiresAtAfter(any(), any(), any()))
                .thenReturn(List.of());
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(provider, date)).thenReturn(true);
        lenient().when(employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true)).thenReturn(List.of());

        List<String> result = slotAvailabilityService.getAvailableSlotsForProvider(provider, 10L, date, null);
        assertTrue(result.isEmpty(),
                "AS-09: un día bloqueado globalmente no debe ofrecer slots disponibles");
    }

    @Test
    void getAvailableSlotsForProvider_employeeBlockedDayReturnsEmptyForThatEmployee() {
        LocalDate date = LocalDate.now().plusDays(1);
        CatalogService svc = buildService(10L, 30);
        mockOpenSchedule(svc, date);

        Employee emp = new Employee();
        emp.setId(7L); emp.setUser(provider); emp.setName("Ana");
        emp.setActive(true); emp.setDeleted(false);
        emp.setAssignedServices(Set.of(svc));

        when(employeeRepository.findById(7L)).thenReturn(Optional.of(emp));
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(provider, date)).thenReturn(false);
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployee(provider, date, emp)).thenReturn(true);

        EmployeeAvailabilityConfig avail = new EmployeeAvailabilityConfig();
        avail.setDayOfWeek(date.getDayOfWeek().getValue());
        avail.setActive(true);
        avail.setStartTime(LocalTime.of(9, 0));
        avail.setEndTime(LocalTime.of(12, 0));
        when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(emp)).thenReturn(List.of(avail));
        lenient().when(slotHoldRepository.findByProviderAndDateAndExpiresAtAfter(any(), any(), any()))
                .thenReturn(List.of());

        List<String> result = slotAvailabilityService.getAvailableSlotsForProvider(provider, 10L, date, 7L);
        assertTrue(result.isEmpty(),
                "AS-10: si el día está bloqueado para el empleado indicado, no debe haber slots");
    }

    @Test
    void getAvailableSlotsForProvider_blockedTimeRangeFiltersOverlappingSlots() {
        LocalDate date = LocalDate.now().plusDays(1);
        CatalogService svc = buildService(10L, 30);
        mockOpenSchedule(svc, date); // 09:00 - 12:00

        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(provider, date)).thenReturn(false);
        when(employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true)).thenReturn(List.of());
        when(appointmentRepository.findByProviderAndDate(provider, date)).thenReturn(List.of());
        lenient().when(slotHoldRepository.findByProviderAndDateAndExpiresAtAfter(any(), any(), any()))
                .thenReturn(List.of());

        Block btr = new Block();
        btr.setProvider(provider);
        btr.setDate(date);
        btr.setStartTime(LocalTime.of(10, 0));
        btr.setEndTime(LocalTime.of(11, 0));
        when(blockRepository.findByProviderAndDate(provider, date)).thenReturn(List.of(btr));

        List<String> result = slotAvailabilityService.getAvailableSlotsForProvider(provider, 10L, date, null);

        assertFalse(result.contains("10:00"), "AS-11: 10:00 cae dentro del rango bloqueado");
        assertFalse(result.contains("10:30"), "AS-11: 10:30 cae dentro del rango bloqueado");
        assertTrue(result.contains("09:00") && result.contains("09:30"),
                "AS-11: los slots previos al rango bloqueado siguen disponibles");
        assertTrue(result.contains("11:00") && result.contains("11:30"),
                "AS-11: los slots posteriores al rango bloqueado siguen disponibles");
    }

    @Test
    void getAvailableSlotsForProvider_existingAppointmentRemovesItsSlot() {
        LocalDate date = LocalDate.now().plusDays(1);
        CatalogService svc = buildService(10L, 30);
        mockOpenSchedule(svc, date);

        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(provider, date)).thenReturn(false);
        when(blockRepository.findByProviderAndDate(provider, date)).thenReturn(List.of());
        when(employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true)).thenReturn(List.of());
        lenient().when(slotHoldRepository.findByProviderAndDateAndExpiresAtAfter(any(), any(), any()))
                .thenReturn(List.of());

        Appointment existing = new Appointment();
        existing.setProvider(provider);
        existing.setDate(date);
        existing.setStartTime(LocalTime.of(10, 0));
        existing.setEndTime(LocalTime.of(10, 30));
        existing.setCancelled(false);
        existing.setEmployee(null);
        when(appointmentRepository.findByProviderAndDate(provider, date)).thenReturn(List.of(existing));

        List<String> result = slotAvailabilityService.getAvailableSlotsForProvider(provider, 10L, date, null);

        assertFalse(result.contains("10:00"),
                "AS-12: el slot ocupado por una cita existente no debe estar disponible");
        assertTrue(result.contains("09:00"),
                "AS-12: los demás slots siguen disponibles");
    }

    @Test
    void availableSlotsHideSlotHeldByAnotherClient() {
        LocalDate date = LocalDate.now().plusDays(3);
        int dayOfWeek = date.getDayOfWeek().getValue();
        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(mockService));
        when(employeeRepository.findById(100L)).thenReturn(Optional.of(mockEmployee));
        when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(mockService))
                .thenReturn(List.of(new ScheduleConfig(1L, mockService, dayOfWeek, true, LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0)));
        when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(mockEmployee))
                .thenReturn(List.of(new EmployeeAvailabilityConfig(1L, mockEmployee, dayOfWeek, true, LocalTime.of(9, 0), LocalTime.of(18, 0), false, null, null)));
        when(slotHoldRepository.findByProviderAndDateAndExpiresAtAfter(eq(provider), eq(date), any()))
                .thenReturn(List.of(heldAt(date, LocalTime.of(10, 0), LocalTime.of(10, 30), "other")));

        List<String> slots = slotAvailabilityService.getAvailableSlotsForProvider(provider, 10L, date, 100L);

        assertTrue(slots.contains("09:00"));
        assertFalse(slots.contains("10:00"), "A held slot must not be offered to other clients");
    }

    @Test
    void ownHoldStaysAvailableWhenExcludedByToken() {
        LocalDate date = LocalDate.now().plusDays(3);
        int dayOfWeek = date.getDayOfWeek().getValue();
        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(mockService));
        when(employeeRepository.findById(100L)).thenReturn(Optional.of(mockEmployee));
        when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(mockService))
                .thenReturn(List.of(new ScheduleConfig(1L, mockService, dayOfWeek, true, LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0)));
        when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(mockEmployee))
                .thenReturn(List.of(new EmployeeAvailabilityConfig(1L, mockEmployee, dayOfWeek, true, LocalTime.of(9, 0), LocalTime.of(18, 0), false, null, null)));
        when(slotHoldRepository.findByProviderAndDateAndExpiresAtAfter(eq(provider), eq(date), any()))
                .thenReturn(List.of(heldAt(date, LocalTime.of(10, 0), LocalTime.of(10, 30), "mine")));

        List<String> slots = slotAvailabilityService.getAvailableSlotsForProvider(provider, 10L, date, 100L, "mine");

        assertTrue(slots.contains("10:00"), "The client's own held slot stays selectable when going back");
    }

    // ---------------------------------------------------------------------
    // Rama de autoasignación (sin empleado puntual, varios candidatos):
    // era el bloque grande de getAvailableSlotsInternal sin cobertura.
    // ---------------------------------------------------------------------

    private Employee buildCandidate(long id, CatalogService svc) {
        Employee e = new Employee();
        e.setId(id);
        e.setUser(provider);
        e.setName("Emp" + id);
        e.setActive(true);
        e.setDeleted(false);
        e.setAssignedServices(new HashSet<>(List.of(svc)));
        return e;
    }

    private EmployeeAvailabilityConfig availFor(Employee e, int dow, LocalTime start, LocalTime end) {
        return new EmployeeAvailabilityConfig(null, e, dow, true, start, end, false, null, null);
    }

    @Test
    void autoAssign_returnsSlotsWhenACandidateIsFree() {
        LocalDate date = LocalDate.now().plusDays(3);
        int dow = date.getDayOfWeek().getValue();
        CatalogService svc = buildService(10L, 30);
        mockOpenSchedule(svc, date); // 09:00 - 12:00

        Employee emp1 = buildCandidate(101L, svc);
        Employee emp2 = buildCandidate(102L, svc);

        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(provider, date)).thenReturn(false);
        when(employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true)).thenReturn(List.of(emp1, emp2));
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployee(provider, date, emp1)).thenReturn(false);
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployee(provider, date, emp2)).thenReturn(false);
        when(blockRepository.findByProviderAndDate(provider, date)).thenReturn(List.of());
        when(appointmentRepository.findByProviderAndDate(provider, date)).thenReturn(List.of());
        when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(emp1))
                .thenReturn(List.of(availFor(emp1, dow, LocalTime.of(9, 0), LocalTime.of(12, 0))));
        // emp2 sólo se consulta si emp1 no estuviera libre (cortocircuito del anyMatch).
        lenient().when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(emp2))
                .thenReturn(List.of(availFor(emp2, dow, LocalTime.of(9, 0), LocalTime.of(12, 0))));

        List<String> slots = slotAvailabilityService.getAvailableSlotsForProvider(provider, 10L, date, null);

        assertEquals(List.of("09:00", "09:30", "10:00", "10:30", "11:00", "11:30"), slots);
    }

    @Test
    void autoAssign_skipsSlotsOutsideCandidateWindowAndOnBreak() {
        LocalDate date = LocalDate.now().plusDays(3);
        int dow = date.getDayOfWeek().getValue();
        CatalogService svc = buildService(10L, 30);
        mockOpenSchedule(svc, date); // 09:00 - 12:00

        Employee emp1 = buildCandidate(101L, svc);
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(provider, date)).thenReturn(false);
        when(employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true)).thenReturn(List.of(emp1));
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployee(provider, date, emp1)).thenReturn(false);
        when(blockRepository.findByProviderAndDate(provider, date)).thenReturn(List.of());
        when(appointmentRepository.findByProviderAndDate(provider, date)).thenReturn(List.of());
        // Disponible 10:00-12:00 con descanso 11:00-11:30.
        when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(emp1)).thenReturn(List.of(
                new EmployeeAvailabilityConfig(null, emp1, dow, true, LocalTime.of(10, 0), LocalTime.of(12, 0),
                        true, LocalTime.of(11, 0), LocalTime.of(11, 30))));

        List<String> slots = slotAvailabilityService.getAvailableSlotsForProvider(provider, 10L, date, null);

        assertFalse(slots.contains("09:00"), "antes de la ventana del empleado");
        assertFalse(slots.contains("09:30"), "antes de la ventana del empleado");
        assertTrue(slots.contains("10:00"));
        assertTrue(slots.contains("10:30"));
        assertFalse(slots.contains("11:00"), "cae dentro del descanso del empleado");
        assertTrue(slots.contains("11:30"));
    }

    @Test
    void autoAssign_skipsSlotsWithCandidateAppointmentOrEmployeeBlock() {
        LocalDate date = LocalDate.now().plusDays(3);
        int dow = date.getDayOfWeek().getValue();
        CatalogService svc = buildService(10L, 30);
        mockOpenSchedule(svc, date); // 09:00 - 12:00

        Employee emp1 = buildCandidate(101L, svc);
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(provider, date)).thenReturn(false);
        when(employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true)).thenReturn(List.of(emp1));
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployee(provider, date, emp1)).thenReturn(false);

        Appointment appt = new Appointment();
        appt.setProvider(provider);
        appt.setDate(date);
        appt.setStartTime(LocalTime.of(10, 0));
        appt.setEndTime(LocalTime.of(10, 30));
        appt.setEmployee(emp1);
        appt.setCancelled(false);
        when(appointmentRepository.findByProviderAndDate(provider, date)).thenReturn(List.of(appt));

        Block empBlock = new Block(provider, emp1, date, LocalTime.of(11, 0), LocalTime.of(11, 30), "capacitacion");
        when(blockRepository.findByProviderAndDate(provider, date)).thenReturn(List.of(empBlock));
        when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(emp1))
                .thenReturn(List.of(availFor(emp1, dow, LocalTime.of(9, 0), LocalTime.of(12, 0))));

        List<String> slots = slotAvailabilityService.getAvailableSlotsForProvider(provider, 10L, date, null);

        assertFalse(slots.contains("10:00"), "turno existente del candidato");
        assertFalse(slots.contains("11:00"), "bloqueo puntual del candidato");
        assertTrue(slots.contains("09:00"));
        assertTrue(slots.contains("11:30"));
    }

    @Test
    void autoAssign_activeEmployeesButNoneAssignedReturnsEmpty() {
        LocalDate date = LocalDate.now().plusDays(3);
        CatalogService svc = buildService(10L, 30);
        mockOpenSchedule(svc, date);

        Employee other = new Employee();
        other.setId(101L);
        other.setUser(provider);
        other.setName("Otro");
        other.setActive(true);
        other.setDeleted(false);
        other.setAssignedServices(new HashSet<>()); // no asignado al servicio

        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(provider, date)).thenReturn(false);
        when(employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true)).thenReturn(List.of(other));
        when(blockRepository.findByProviderAndDate(provider, date)).thenReturn(List.of());

        List<String> slots = slotAvailabilityService.getAvailableSlotsForProvider(provider, 10L, date, null);

        assertTrue(slots.isEmpty(),
                "hay empleados activos pero ninguno asignado al servicio: no se ofrecen slots globales");
    }

    @Test
    void autoAssign_globalBlockedRangeFiltersSlotsForAllCandidates() {
        LocalDate date = LocalDate.now().plusDays(3);
        int dow = date.getDayOfWeek().getValue();
        CatalogService svc = buildService(10L, 30);
        mockOpenSchedule(svc, date); // 09:00 - 12:00

        Employee emp1 = buildCandidate(101L, svc);
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(provider, date)).thenReturn(false);
        when(employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true)).thenReturn(List.of(emp1));
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployee(provider, date, emp1)).thenReturn(false);
        when(appointmentRepository.findByProviderAndDate(provider, date)).thenReturn(List.of());

        Block global = new Block(provider, null, date, LocalTime.of(10, 0), LocalTime.of(11, 0), "evento");
        when(blockRepository.findByProviderAndDate(provider, date)).thenReturn(List.of(global));
        when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(emp1))
                .thenReturn(List.of(availFor(emp1, dow, LocalTime.of(9, 0), LocalTime.of(12, 0))));

        List<String> slots = slotAvailabilityService.getAvailableSlotsForProvider(provider, 10L, date, null);

        assertFalse(slots.contains("10:00"), "rango global bloqueado");
        assertFalse(slots.contains("10:30"), "rango global bloqueado");
        assertTrue(slots.contains("09:00"));
        assertTrue(slots.contains("11:00"));
    }

    @Test
    void autoAssign_skipsSlotHeldForCandidate() {
        LocalDate date = LocalDate.now().plusDays(3);
        int dow = date.getDayOfWeek().getValue();
        CatalogService svc = buildService(10L, 30);
        mockOpenSchedule(svc, date); // 09:00 - 12:00

        Employee emp1 = buildCandidate(101L, svc);
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(provider, date)).thenReturn(false);
        when(employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true)).thenReturn(List.of(emp1));
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployee(provider, date, emp1)).thenReturn(false);
        when(blockRepository.findByProviderAndDate(provider, date)).thenReturn(List.of());
        when(appointmentRepository.findByProviderAndDate(provider, date)).thenReturn(List.of());
        when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(emp1))
                .thenReturn(List.of(availFor(emp1, dow, LocalTime.of(9, 0), LocalTime.of(12, 0))));

        SlotHold hold = new SlotHold(provider, emp1, svc, date, LocalTime.of(10, 0), LocalTime.of(10, 30),
                "tok", LocalDateTime.now().plusMinutes(10), LocalDateTime.now());
        when(slotHoldRepository.findByProviderAndDateAndExpiresAtAfter(eq(provider), eq(date), any()))
                .thenReturn(List.of(hold));

        List<String> slots = slotAvailabilityService.getAvailableSlotsForProvider(provider, 10L, date, null);

        assertFalse(slots.contains("10:00"), "slot retenido por un hold del candidato");
        assertTrue(slots.contains("09:00"));
    }

    @Test
    void getAvailableSlotsForProvider_serviceNotFound_throws404() {
        when(catalogServiceRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> slotAvailabilityService.getAvailableSlotsForProvider(provider, 99L, LocalDate.now().plusDays(1), null));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void getAvailableSlotsForProvider_serviceOfOtherProvider_throws404() {
        User otherProvider = new User("otro@test.com", "pass", UserRole.ADMIN);
        otherProvider.setId(2L);
        CatalogService otherService = new CatalogService("Otro", 30, BigDecimal.TEN, otherProvider);
        otherService.setId(20L);
        when(catalogServiceRepository.findById(20L)).thenReturn(Optional.of(otherService));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> slotAvailabilityService.getAvailableSlotsForProvider(provider, 20L, LocalDate.now().plusDays(1), null));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }
}

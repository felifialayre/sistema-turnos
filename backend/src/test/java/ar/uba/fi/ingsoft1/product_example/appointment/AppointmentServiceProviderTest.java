package ar.uba.fi.ingsoft1.product_example.appointment;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.catalog.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.employee.Employee;
import ar.uba.fi.ingsoft1.product_example.employee.EmployeeAvailabilityConfig;
import ar.uba.fi.ingsoft1.product_example.employee.EmployeeAvailabilityConfigRepository;
import ar.uba.fi.ingsoft1.product_example.employee.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfig;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfigRepository;
import ar.uba.fi.ingsoft1.product_example.telegram.TelegramBotService;
import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.UserRole;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceProviderTest {

    @Mock private AppointmentRepository appointmentRepository;
    @Mock private BlockedDayRepository blockedDayRepository;
    @Mock private BlockedTimeRangeRepository blockedTimeRangeRepository;
    @Mock private CatalogServiceRepository catalogServiceRepository;
    @Mock private ScheduleConfigRepository scheduleConfigRepository;
    @Mock private UserRepository userRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private EmployeeAvailabilityConfigRepository availabilityRepository;
    @Mock private SlotHoldRepository slotHoldRepository;
    @Mock private TelegramBotService telegramBotService;
    @Mock private SlotHoldService slotHoldService;
    @Mock private CurrentUserResolver currentUserResolver;
    @org.mockito.Spy private LocalScheduleService localScheduleService = new LocalScheduleService();
    @org.mockito.Spy private RefundCalculator refundCalculator = new RefundCalculator();

    @InjectMocks private AppointmentService appointmentService;

    private User provider;

    @BeforeEach
    void setUp() {
        provider = new User();
        provider.setId(1L);
        provider.setUsername("prestador@test.com");
        provider.setRole(UserRole.ADMIN);
        // Jornada del local full-week para que estos tests no entren en el control nuevo.
        provider.setDiasAtencion("1,2,3,4,5,6,7");
        provider.setHorariosPorDia(
                "{\"1\":\"00:00-23:59\",\"2\":\"00:00-23:59\",\"3\":\"00:00-23:59\","
              + "\"4\":\"00:00-23:59\",\"5\":\"00:00-23:59\",\"6\":\"00:00-23:59\",\"7\":\"00:00-23:59\"}");

        JwtUserDetails d = new JwtUserDetails("prestador@test.com", UserRole.ADMIN, "x", "Pedro");
        Authentication auth = mock(Authentication.class);
        lenient().when(auth.getPrincipal()).thenReturn(d);
        SecurityContext ctx = mock(SecurityContext.class);
        lenient().when(ctx.getAuthentication()).thenReturn(auth);
        SecurityContextHolder.setContext(ctx);
        lenient().when(userRepository.findByUsername("prestador@test.com")).thenReturn(Optional.of(provider));
        lenient().when(currentUserResolver.get()).thenReturn(provider);

        // Delego en la lógica real de SlotHoldService para mantener semántica de holds activos y filtros.
        lenient().when(slotHoldService.findActiveHolds(any(), any(), any())).thenAnswer(inv -> {
            User pArg = inv.getArgument(0);
            LocalDate dateArg = inv.getArgument(1);
            String excludeToken = inv.getArgument(2);
            return slotHoldRepository.findByProviderAndDateAndExpiresAtAfter(pArg, dateArg, LocalDateTime.now())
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
    }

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

    @Test
    void getBlockedDaysInRange_emptyRepoReturnsEmptyList() {
        when(blockedDayRepository.findByProviderAndDateBetween(eq(provider), any(), any()))
                .thenReturn(List.of());

        List<String> result = appointmentService.getBlockedDaysInRange(
                LocalDate.now(), LocalDate.now().plusDays(7), null);
        assertTrue(result.isEmpty());
    }

    @Test
    void getBlockedDaysInRange_returnsGlobalBlocksWhenEmployeeIdIsNull() {
        BlockedDay b = new BlockedDay(provider, LocalDate.of(2026, 5, 25), "x", null);
        when(blockedDayRepository.findByProviderAndDateBetween(eq(provider), any(), any()))
                .thenReturn(List.of(b));

        List<String> result = appointmentService.getBlockedDaysInRange(
                LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 31), null);
        assertEquals(List.of("2026-05-25"), result);
    }

    @Test
    void getBlockedDaysInRange_filtersByEmployeeId() {
        Employee emp = new Employee(); emp.setId(7L); emp.setUser(provider);
        BlockedDay global = new BlockedDay(provider, LocalDate.of(2026, 5, 10), null, null);
        BlockedDay forEmp = new BlockedDay(provider, LocalDate.of(2026, 5, 20), null, emp);
        Employee other = new Employee(); other.setId(8L); other.setUser(provider);
        BlockedDay otherEmp = new BlockedDay(provider, LocalDate.of(2026, 5, 25), null, other);

        when(blockedDayRepository.findByProviderAndDateBetween(eq(provider), any(), any()))
                .thenReturn(List.of(global, forEmp, otherEmp));

        List<String> result = appointmentService.getBlockedDaysInRange(
                LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 31), 7L);
        assertTrue(result.contains("2026-05-10"));
        assertTrue(result.contains("2026-05-20"));
        assertFalse(result.contains("2026-05-25"));
    }

    @Test
    void getBlockedDayDetailsInRange_returnsDtoWithEmployeeName() {
        Employee emp = new Employee(); emp.setId(7L); emp.setName("Ana"); emp.setUser(provider);
        BlockedDay b = new BlockedDay(provider, LocalDate.of(2026, 5, 25), "vacaciones", emp);

        when(blockedDayRepository.findByProviderAndDateBetween(eq(provider), any(), any()))
                .thenReturn(List.of(b));

        List<BlockedDayDetailDTO> result = appointmentService.getBlockedDayDetailsInRange(
                LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 31));
        assertEquals(1, result.size());
        assertEquals("Ana", result.get(0).employeeName());
        assertEquals(7L, result.get(0).employeeId());
    }

    @Test
    void unblockDay_existingBlockedDayIsDeleted() {
        BlockedDay b = new BlockedDay(provider, LocalDate.of(2026, 5, 25), null, null);
        when(blockedDayRepository.findByProviderAndDateAndEmployeeIsNull(provider, LocalDate.of(2026, 5, 25)))
                .thenReturn(Optional.of(b));

        appointmentService.unblockDay(LocalDate.of(2026, 5, 25), null);

        verify(blockedDayRepository).delete(b);
    }

    @Test
    void unblockDay_nonExistentBlockedDayReturns404() {
        when(blockedDayRepository.findByProviderAndDateAndEmployeeIsNull(eq(provider), any()))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> appointmentService.unblockDay(LocalDate.of(2026, 5, 25), null));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void blockDay_withoutCancelExisting_doesNotSaveExistingAppointmentsAsCancelled() {
        LocalDate date = LocalDate.now().plusDays(2);
        Appointment activo = new Appointment();
        activo.setId(1L); activo.setProvider(provider); activo.setDate(date); activo.setCancelled(false);

        lenient().when(appointmentRepository.findByProviderAndDate(provider, date)).thenReturn(List.of(activo));
        lenient().when(blockedTimeRangeRepository.findByProviderAndDate(provider, date)).thenReturn(List.of());
        when(blockedDayRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        appointmentService.blockDay(new BlockDayDTO(date, "x", null), false);

        verify(appointmentRepository, never()).save(any(Appointment.class));
        verify(blockedDayRepository).save(any(BlockedDay.class));
    }

    @Test
    void previewBlockDay_withEmployeeIdFiltersByThatEmployee() {
        LocalDate date = LocalDate.now().plusDays(1);
        Employee emp1 = new Employee(); emp1.setId(7L); emp1.setUser(provider);
        Employee emp2 = new Employee(); emp2.setId(8L); emp2.setUser(provider);

        Appointment a1 = new Appointment();
        a1.setEmployee(emp1); a1.setClientName("Ana"); a1.setCancelled(false); a1.setDate(date);
        Appointment a2 = new Appointment();
        a2.setEmployee(emp2); a2.setClientName("Bob"); a2.setCancelled(false); a2.setDate(date);

        when(appointmentRepository.findByProviderAndDate(provider, date)).thenReturn(List.of(a1, a2));
        when(employeeRepository.findById(7L)).thenReturn(Optional.of(emp1));
        when(blockedDayRepository.findByProviderAndDateAndEmployee(provider, date, emp1))
                .thenReturn(Optional.empty());

        BlockDayPreviewDTO preview = appointmentService.previewBlockDay(date, 7L);

        assertEquals(Integer.valueOf(1), preview.affectedAppointments());
        assertEquals(List.of("Ana"), preview.clientNames());
    }

    @Test
    void getAvailableSlotsForProvider_globallyBlockedDayReturnsEmpty() {
        LocalDate date = LocalDate.now().plusDays(1);
        CatalogService svc = mockService(10L, 30);
        mockOpenSchedule(svc, date);
        lenient().when(slotHoldRepository.findByProviderAndDateAndExpiresAtAfter(any(), any(), any()))
                .thenReturn(List.of());
        when(blockedDayRepository.existsByProviderAndDateAndEmployeeIsNull(provider, date)).thenReturn(true);
        lenient().when(employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true)).thenReturn(List.of());

        List<String> result = appointmentService.getAvailableSlotsForProvider(provider, 10L, date, null);
        assertTrue(result.isEmpty(),
                "AS-09: un día bloqueado globalmente no debe ofrecer slots disponibles");
    }

    @Test
    void getAvailableSlotsForProvider_employeeBlockedDayReturnsEmptyForThatEmployee() {
        LocalDate date = LocalDate.now().plusDays(1);
        CatalogService svc = mockService(10L, 30);
        mockOpenSchedule(svc, date);

        Employee emp = new Employee();
        emp.setId(7L); emp.setUser(provider); emp.setName("Ana");
        emp.setActive(true); emp.setDeleted(false);
        emp.setAssignedServices(Set.of(svc));

        when(employeeRepository.findById(7L)).thenReturn(Optional.of(emp));
        when(blockedDayRepository.existsByProviderAndDateAndEmployeeIsNull(provider, date)).thenReturn(false);
        when(blockedDayRepository.existsByProviderAndDateAndEmployee(provider, date, emp)).thenReturn(true);

        // mock de availabilityRepository para que no falle antes del blocked check
        EmployeeAvailabilityConfig avail = new EmployeeAvailabilityConfig();
        avail.setDayOfWeek(date.getDayOfWeek().getValue());
        avail.setActive(true);
        avail.setStartTime(LocalTime.of(9, 0));
        avail.setEndTime(LocalTime.of(12, 0));
        when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(emp)).thenReturn(List.of(avail));
        lenient().when(slotHoldRepository.findByProviderAndDateAndExpiresAtAfter(any(), any(), any()))
                .thenReturn(List.of());

        List<String> result = appointmentService.getAvailableSlotsForProvider(provider, 10L, date, 7L);
        assertTrue(result.isEmpty(),
                "AS-10: si el día está bloqueado para el empleado indicado, no debe haber slots");
    }

    @Test
    void getAvailableSlotsForProvider_blockedTimeRangeFiltersOverlappingSlots() {
        LocalDate date = LocalDate.now().plusDays(1);
        CatalogService svc = mockService(10L, 30);
        mockOpenSchedule(svc, date); // 09:00 - 12:00

        when(blockedDayRepository.existsByProviderAndDateAndEmployeeIsNull(provider, date)).thenReturn(false);
        when(employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true)).thenReturn(List.of());
        when(appointmentRepository.findByProviderAndDate(provider, date)).thenReturn(List.of());
        lenient().when(slotHoldRepository.findByProviderAndDateAndExpiresAtAfter(any(), any(), any()))
                .thenReturn(List.of());

        BlockedTimeRange btr = new BlockedTimeRange();
        btr.setProvider(provider);
        btr.setDate(date);
        btr.setStartTime(LocalTime.of(10, 0));
        btr.setEndTime(LocalTime.of(11, 0));
        when(blockedTimeRangeRepository.findByProviderAndDate(provider, date)).thenReturn(List.of(btr));

        List<String> result = appointmentService.getAvailableSlotsForProvider(provider, 10L, date, null);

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
        CatalogService svc = mockService(10L, 30);
        mockOpenSchedule(svc, date);

        when(blockedDayRepository.existsByProviderAndDateAndEmployeeIsNull(provider, date)).thenReturn(false);
        when(blockedTimeRangeRepository.findByProviderAndDate(provider, date)).thenReturn(List.of());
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

        List<String> result = appointmentService.getAvailableSlotsForProvider(provider, 10L, date, null);

        assertFalse(result.contains("10:00"),
                "AS-12: el slot ocupado por una cita existente no debe estar disponible");
        assertTrue(result.contains("09:00"),
                "AS-12: los demás slots siguen disponibles");
    }

    @Test
    void createAppointmentForProvider_autoAssignsFirstAvailableEmployee() {
        LocalDate date = LocalDate.now().plusDays(1);
        CatalogService svc = mockService(10L, 30);
        mockOpenSchedule(svc, date);

        Employee emp1 = new Employee();
        emp1.setId(1L); emp1.setUser(provider); emp1.setName("Ana");
        emp1.setActive(true); emp1.setDeleted(false);
        emp1.setAssignedServices(Set.of(svc));

        Employee emp2 = new Employee();
        emp2.setId(2L); emp2.setUser(provider); emp2.setName("Bob");
        emp2.setActive(true); emp2.setDeleted(false);
        emp2.setAssignedServices(Set.of(svc));

        when(employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true))
                .thenReturn(List.of(emp1, emp2));
        when(blockedDayRepository.existsByProviderAndDateAndEmployeeIsNull(provider, date)).thenReturn(false);
        when(blockedDayRepository.existsByProviderAndDateAndEmployee(eq(provider), eq(date), any(Employee.class)))
                .thenReturn(false);
        when(blockedTimeRangeRepository.findByProviderAndDate(provider, date)).thenReturn(List.of());
        when(appointmentRepository.findByProviderAndDate(provider, date)).thenReturn(List.of());
        when(appointmentRepository.findByProviderAndDateBetween(eq(provider), any(), any())).thenReturn(List.of());
        when(appointmentRepository.existsOverlappingEmployeeSlot(any(), any(), any(), any(), any())).thenReturn(false);
        lenient().when(slotHoldRepository.findByProviderAndDateAndExpiresAtAfter(any(), any(), any()))
                .thenReturn(List.of());

        EmployeeAvailabilityConfig avail = new EmployeeAvailabilityConfig();
        avail.setDayOfWeek(date.getDayOfWeek().getValue());
        avail.setActive(true);
        avail.setStartTime(LocalTime.of(9, 0));
        avail.setEndTime(LocalTime.of(12, 0));
        when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(any())).thenReturn(List.of(avail));

        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(i -> i.getArgument(0));

        AppointmentCreateDTO dto = new AppointmentCreateDTO(
                10L, null, date, LocalTime.of(9, 0),
                "Cliente X", null, null, "1122334455", null, null, null, null, null, null);

        appointmentService.createAppointmentForProvider(provider, dto, false);

        ArgumentCaptor<Appointment> captor = ArgumentCaptor.forClass(Appointment.class);
        verify(appointmentRepository).save(captor.capture());
        Appointment saved = captor.getValue();

        assertNotNull(saved.getEmployee(), "AS-13: debe asignar automáticamente un empleado");
        assertSame(svc, saved.getCatalogService());
        assertEquals(LocalTime.of(9, 0), saved.getStartTime());
    }

    @Test
    void createAppointmentForProvider_withCreatedManuallyTrue_persistsFlag() {
        LocalDate date = LocalDate.now().plusDays(1);
        CatalogService svc = mockService(10L, 30);
        mockOpenSchedule(svc, date);

        Employee emp = new Employee();
        emp.setId(7L); emp.setUser(provider); emp.setName("Ana");
        emp.setActive(true); emp.setDeleted(false);
        emp.setAssignedServices(Set.of(svc));

        when(employeeRepository.findById(7L)).thenReturn(Optional.of(emp));
        lenient().when(employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true)).thenReturn(List.of(emp));

        EmployeeAvailabilityConfig avail = new EmployeeAvailabilityConfig();
        avail.setDayOfWeek(date.getDayOfWeek().getValue());
        avail.setActive(true);
        avail.setStartTime(LocalTime.of(9, 0));
        avail.setEndTime(LocalTime.of(12, 0));
        when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(emp)).thenReturn(List.of(avail));

        when(blockedDayRepository.existsByProviderAndDateAndEmployeeIsNull(provider, date)).thenReturn(false);
        when(blockedDayRepository.existsByProviderAndDateAndEmployee(provider, date, emp)).thenReturn(false);
        when(blockedTimeRangeRepository.findByProviderAndDate(provider, date)).thenReturn(List.of());
        when(appointmentRepository.existsOverlappingEmployeeSlot(provider, emp, date,
                LocalTime.of(9, 0), LocalTime.of(9, 30))).thenReturn(false);
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(i -> i.getArgument(0));

        AppointmentCreateDTO dto = new AppointmentCreateDTO(
                10L, 7L, date, LocalTime.of(9, 0),
                "Cliente Manual", null, null, "1100000000", null, null, null, null, null, null);

        appointmentService.createAppointmentForProvider(provider, dto, true);

        ArgumentCaptor<Appointment> captor = ArgumentCaptor.forClass(Appointment.class);
        verify(appointmentRepository).save(captor.capture());
        Appointment saved = captor.getValue();

        assertTrue(saved.getCreatedManually(),
                "AS-14: la cita debe quedar marcada como createdManually=true");
        assertEquals("Cliente Manual", saved.getClientName());
        assertEquals(emp, saved.getEmployee());
        verify(telegramBotService, never()).sendAppointmentConfirmation(any(), any(), any());
    }
}
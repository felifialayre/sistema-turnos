package ar.uba.fi.ingsoft1.product_example.appointment.availability;
import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentCreateDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.AppointmentBookingService;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.Block;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.BlockRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.SlotHold;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.SlotHoldRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.SlotHoldService;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.ClientCancellationCounterService;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.RefundCalculator;
import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.repository.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeAvailabilityConfigRepository;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfig;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfigRepository;
import ar.uba.fi.ingsoft1.product_example.telegram.notification.TelegramNotificationService;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.repository.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;

/**
 * Tests de integración del filtro de horario del local con AppointmentService.
 * Los tests unitarios del helper en sí viven en {@link LocalScheduleServiceTest}.
 */
@ExtendWith(MockitoExtension.class)
class LocalHoursFilterTest {

    @Mock private AppointmentRepository appointmentRepository;
    @Mock private BlockRepository blockRepository;
    @Mock private CatalogServiceRepository catalogServiceRepository;
    @Mock private ScheduleConfigRepository scheduleConfigRepository;
    @Mock private UserRepository userRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private EmployeeAvailabilityConfigRepository availabilityRepository;
    @Mock private SlotHoldRepository slotHoldRepository;
    @Mock private ClientCancellationCounterService cancellationCounterService;
    @Mock private TelegramNotificationService telegramNotificationService;
    @Mock private SlotHoldService slotHoldService;
    @Mock private CurrentUserResolver currentUserResolver;

    // LocalScheduleService va como Spy: usa la lógica real, no un mock,
    // así los tests de acá ejercitan la cascada completa (Appointment → Local).
    @Spy private LocalScheduleService localScheduleService = new LocalScheduleService();
    @Spy private RefundCalculator refundCalculator = new RefundCalculator();

    @InjectMocks private AppointmentBookingService appointmentService;
    @InjectMocks private SlotAvailabilityService slotAvailabilityService;

    private User provider;
    // Apuntamos siempre al próximo LUNES/SÁBADO en el futuro: con fechas hardcoded los tests
    // empezaban a romperse cuando la fecha pasaba (el service rechaza turnos en el pasado con 400).
    private static final LocalDate LUNES =
            LocalDate.now().with(java.time.DayOfWeek.MONDAY).plusWeeks(2);
    private static final LocalDate SABADO = LUNES.plusDays(5);

    @BeforeEach
    void setUp() {
        provider = new User();
        provider.setId(1L);
        provider.setUsername("prestador@test.com");
        provider.setRole(UserRole.ADMIN);

        JwtUserDetails d = new JwtUserDetails("prestador@test.com", UserRole.ADMIN, "x", "Pedro");
        Authentication auth = mock(Authentication.class);
        lenient().when(auth.getPrincipal()).thenReturn(d);
        SecurityContext ctx = mock(SecurityContext.class);
        lenient().when(ctx.getAuthentication()).thenReturn(auth);
        SecurityContextHolder.setContext(ctx);
        lenient().when(userRepository.findByUsername("prestador@test.com"))
                .thenReturn(Optional.of(provider));
        lenient().when(currentUserResolver.getCurrentUser()).thenReturn(provider);

        // Delega en la lógica real de SlotHoldService para mantener semántica de holds activos y filtros.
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

    // ---------- Integración con createAppointmentForProvider ----------

    private AppointmentCreateDTO buildCreateDto(LocalTime startTime) {
        return new AppointmentCreateDTO(
                10L,                  // catalogServiceId
                null,                 // employeeId
                LUNES,                // date
                startTime,            // startTime
                "Ana",                // clientName
                "Cliente",            // clientLastName
                "ana@x.com",          // clientEmail
                "1234",               // clientPhone
                null,                 // internalNote
                null,                 // telegramChatId
                null,                 // paymentStatus
                null,                 // amountPaid
                null,                 // paymentMethod
                null);                // holdToken
    }

    private CatalogService buildService() {
        CatalogService svc = new CatalogService();
        svc.setId(10L);
        svc.setUser(provider);
        svc.setActive(true);
        svc.setDurationMinutes(60);
        return svc;
    }

    @Test
    void createAppointment_fueraDeJornadaLocal_lanza400() {
        provider.setDiasAtencion("1");
        provider.setHorariosPorDia("{\"1\":\"09:00-18:00\"}");

        CatalogService svc = buildService();
        lenient().when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(svc));

        AppointmentCreateDTO dto = buildCreateDto(LocalTime.of(19, 0));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> appointmentService.createAppointmentForProvider(provider, dto, true));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason() != null && ex.getReason().contains("fuera de la jornada"),
                "esperaba mensaje fuera-jornada, fue: " + ex.getReason());
    }

    @Test
    void createAppointment_prestadorSinJornadaConfigurada_lanza400() {
        CatalogService svc = buildService();
        lenient().when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(svc));

        AppointmentCreateDTO dto = buildCreateDto(LocalTime.of(10, 0));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> appointmentService.createAppointmentForProvider(provider, dto, true));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason() != null && ex.getReason().contains("no configuró"),
                "esperaba mensaje sin-configurar, fue: " + ex.getReason());
    }

    // ---------- Integración con getAvailableSlotsForProvider ----------

    private ScheduleConfig buildSchedule(CatalogService svc, int dayOfWeek, LocalTime start, LocalTime end) {
        return new ScheduleConfig(null, svc, dayOfWeek, true, start, end, 60, 0);
    }

    private void stubEmptyEnvironment(CatalogService svc, LocalDate date) {
        lenient().when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(svc));
        lenient().when(employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true))
                .thenReturn(java.util.List.of());
        lenient().when(appointmentRepository.findByProviderAndDate(provider, date))
                .thenReturn(java.util.List.of());
        lenient().when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(provider, date))
                .thenReturn(false);
        lenient().when(blockRepository.findByProviderAndDate(provider, date))
                .thenReturn(java.util.List.of());
        lenient().when(slotHoldRepository.findByProviderAndDateAndExpiresAtAfter(
                org.mockito.ArgumentMatchers.eq(provider),
                org.mockito.ArgumentMatchers.eq(date),
                org.mockito.ArgumentMatchers.any()))
                .thenReturn(java.util.List.of());
    }

    @Test
    void getAvailableSlots_diaCerradoEnElLocal_devuelveListaVacia() {
        provider.setDiasAtencion("1,2,3,4,5"); // sin sábado
        provider.setHorariosPorDia("{\"1\":\"09:00-18:00\"}");

        CatalogService svc = buildService();
        lenient().when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(svc))
                .thenReturn(java.util.List.of(buildSchedule(svc, 6, LocalTime.of(9, 0), LocalTime.of(18, 0))));
        stubEmptyEnvironment(svc, SABADO);

        java.util.List<String> slots = slotAvailabilityService.getAvailableSlotsForProvider(
                provider, 10L, SABADO, null, null);
        assertTrue(slots.isEmpty(), "esperaba lista vacía, fue: " + slots);
    }

    @Test
    void getAvailableSlots_servicioSeExtiendeMasQueLocal_recortaAlCierreDelLocal() {
        provider.setDiasAtencion("1");
        provider.setHorariosPorDia("{\"1\":\"09:00-18:00\"}");

        CatalogService svc = buildService();
        lenient().when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(svc))
                .thenReturn(java.util.List.of(buildSchedule(svc, 1, LocalTime.of(9, 0), LocalTime.of(22, 0))));
        stubEmptyEnvironment(svc, LUNES);

        java.util.List<String> slots = slotAvailabilityService.getAvailableSlotsForProvider(
                provider, 10L, LUNES, null, null);

        assertTrue(slots.contains("17:00"), "esperaba 17:00 incluido, fue: " + slots);
        assertTrue(slots.stream().noneMatch(s -> s.compareTo("18:00") >= 0),
                "esperaba sin slots >= 18:00, fue: " + slots);
    }

    @Test
    void getAvailableSlots_prestadorSinJornada_devuelveListaVacia() {
        CatalogService svc = buildService();
        lenient().when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(svc))
                .thenReturn(java.util.List.of(buildSchedule(svc, 1, LocalTime.of(9, 0), LocalTime.of(18, 0))));
        stubEmptyEnvironment(svc, LUNES);

        java.util.List<String> slots = slotAvailabilityService.getAvailableSlotsForProvider(
                provider, 10L, LUNES, null, null);
        assertTrue(slots.isEmpty(), "esperaba [], fue: " + slots);
    }
}

package ar.uba.fi.ingsoft1.product_example.appointment;

import java.lang.reflect.Method;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.catalog.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.employee.EmployeeAvailabilityConfigRepository;
import ar.uba.fi.ingsoft1.product_example.employee.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfigRepository;
import ar.uba.fi.ingsoft1.product_example.telegram.TelegramBotService;
import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.UserRole;

@ExtendWith(MockitoExtension.class)
class LocalHoursGateTest {

    @Mock private AppointmentRepository appointmentRepository;
    @Mock private BlockedDayRepository blockedDayRepository;
    @Mock private BlockedTimeRangeRepository blockedTimeRangeRepository;
    @Mock private CatalogServiceRepository catalogServiceRepository;
    @Mock private ScheduleConfigRepository scheduleConfigRepository;
    @Mock private UserRepository userRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private EmployeeAvailabilityConfigRepository availabilityRepository;
    @Mock private SlotHoldRepository slotHoldRepository;
    @Mock private ClientCancellationCounterService cancellationCounterService;
    @Mock private TelegramBotService telegramBotService;

    @InjectMocks private AppointmentService appointmentService;

    private User provider;
    // 2026-06-01 es LUNES (dayOfWeek = 1), 2026-06-06 es SÁBADO (dayOfWeek = 6).
    private static final LocalDate LUNES = LocalDate.of(2026, 6, 1);
    private static final LocalDate SABADO = LocalDate.of(2026, 6, 6);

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
    }

    private Optional<?> callComputeLocalWindow(LocalDate date) throws Exception {
        Method m = AppointmentService.class.getDeclaredMethod(
                "computeLocalWindow", User.class, LocalDate.class);
        m.setAccessible(true);
        return (Optional<?>) m.invoke(appointmentService, provider, date);
    }

    private void callValidate(LocalDate date, LocalTime start, int duration) throws Throwable {
        Method m = AppointmentService.class.getDeclaredMethod(
                "validateSlotWithinLocalHours",
                User.class, LocalDate.class, LocalTime.class, int.class);
        m.setAccessible(true);
        try {
            m.invoke(appointmentService, provider, date, start, duration);
        } catch (java.lang.reflect.InvocationTargetException ite) {
            throw ite.getCause();
        }
    }

    // ---------- computeLocalWindow ----------

    @Test
    void computeLocalWindow_localSinConfigurar_devuelveEmpty() throws Exception {
        assertTrue(callComputeLocalWindow(LUNES).isEmpty());
    }

    @Test
    void computeLocalWindow_diaNoEnDiasAtencion_devuelveEmpty() throws Exception {
        provider.setDiasAtencion("1,2,3,4,5");
        provider.setHorariosPorDia("{\"1\":\"09:00-18:00\"}");
        assertTrue(callComputeLocalWindow(SABADO).isEmpty());
    }

    @Test
    void computeLocalWindow_perDiaTienePrioridadSobreGeneral() throws Exception {
        provider.setDiasAtencion("1");
        provider.setHorariosPorDia("{\"1\":\"08:00-12:00\"}");
        provider.setHorarioApertura("09:00");
        provider.setHorarioCierre("18:00");
        Object window = callComputeLocalWindow(LUNES).orElseThrow();
        Method open = window.getClass().getDeclaredMethod("open");
        Method close = window.getClass().getDeclaredMethod("close");
        assertEquals(LocalTime.of(8, 0), open.invoke(window));
        assertEquals(LocalTime.of(12, 0), close.invoke(window));
    }

    @Test
    void computeLocalWindow_fallbackAlGeneralCuandoNoHayPerDia() throws Exception {
        provider.setDiasAtencion("1");
        provider.setHorarioApertura("10:00");
        provider.setHorarioCierre("19:00");
        Object window = callComputeLocalWindow(LUNES).orElseThrow();
        Method open = window.getClass().getDeclaredMethod("open");
        Method close = window.getClass().getDeclaredMethod("close");
        assertEquals(LocalTime.of(10, 0), open.invoke(window));
        assertEquals(LocalTime.of(19, 0), close.invoke(window));
    }

    @Test
    void computeLocalWindow_diaListadoSinHorasNiPerDiaNiGeneral_devuelveEmpty() throws Exception {
        provider.setDiasAtencion("1");
        assertTrue(callComputeLocalWindow(LUNES).isEmpty());
    }

    // ---------- validateSlotWithinLocalHours ----------

    @Test
    void validate_localSinConfigurar_lanza400ConMensajeEspecifico() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> callValidate(LUNES, LocalTime.of(10, 0), 60));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason() != null && ex.getReason().contains("no configuró"),
                "esperaba mensaje de sin-configurar, fue: " + ex.getReason());
    }

    @Test
    void validate_diaCerrado_lanza400ConMensajeFueraDeJornada() {
        provider.setDiasAtencion("1,2,3,4,5");
        provider.setHorariosPorDia("{\"1\":\"09:00-18:00\"}");
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> callValidate(SABADO, LocalTime.of(10, 0), 60));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason() != null && ex.getReason().contains("fuera de la jornada"),
                "esperaba mensaje fuera-jornada, fue: " + ex.getReason());
    }

    @Test
    void validate_slotDentroDeVentana_noLanza() {
        provider.setDiasAtencion("1");
        provider.setHorariosPorDia("{\"1\":\"09:00-18:00\"}");
        assertDoesNotThrow(() -> callValidate(LUNES, LocalTime.of(10, 0), 60));
    }

    @Test
    void validate_slotTerminaJustoAlCierre_noLanza() {
        provider.setDiasAtencion("1");
        provider.setHorariosPorDia("{\"1\":\"09:00-18:00\"}");
        // 17:00 + 60 min = 18:00 exacto, debe permitirse
        assertDoesNotThrow(() -> callValidate(LUNES, LocalTime.of(17, 0), 60));
    }

    @Test
    void validate_slotTerminaPasadoElCierre_lanza400() {
        provider.setDiasAtencion("1");
        provider.setHorariosPorDia("{\"1\":\"09:00-18:00\"}");
        // 17:30 + 60 min = 18:30, fuera
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> callValidate(LUNES, LocalTime.of(17, 30), 60));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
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

    private ar.uba.fi.ingsoft1.product_example.catalog.CatalogService buildService() {
        ar.uba.fi.ingsoft1.product_example.catalog.CatalogService svc =
                new ar.uba.fi.ingsoft1.product_example.catalog.CatalogService();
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

        ar.uba.fi.ingsoft1.product_example.catalog.CatalogService svc = buildService();
        lenient().when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(svc));

        // 19:00, fuera del cierre 18:00
        AppointmentCreateDTO dto = buildCreateDto(LocalTime.of(19, 0));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> appointmentService.createAppointmentForProvider(provider, dto, true));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason() != null && ex.getReason().contains("fuera de la jornada"),
                "esperaba mensaje fuera-jornada, fue: " + ex.getReason());
    }

    @Test
    void createAppointment_prestadorSinJornadaConfigurada_lanza400() {
        // provider con todos los campos de jornada en null
        ar.uba.fi.ingsoft1.product_example.catalog.CatalogService svc = buildService();
        lenient().when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(svc));

        AppointmentCreateDTO dto = buildCreateDto(LocalTime.of(10, 0));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> appointmentService.createAppointmentForProvider(provider, dto, true));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason() != null && ex.getReason().contains("no configuró"),
                "esperaba mensaje sin-configurar, fue: " + ex.getReason());
    }

    // ---------- Integración con getAvailableSlotsForProvider ----------

    private ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfig buildSchedule(
            ar.uba.fi.ingsoft1.product_example.catalog.CatalogService svc,
            int dayOfWeek, LocalTime start, LocalTime end) {
        return new ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfig(
                null, svc, dayOfWeek, true, start, end, 60, 0);
    }

    private void stubEmptyEnvironment(ar.uba.fi.ingsoft1.product_example.catalog.CatalogService svc, LocalDate date) {
        lenient().when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(svc));
        lenient().when(employeeRepository.findByUserAndActiveAndDeletedFalse(provider, true))
                .thenReturn(java.util.List.of());
        lenient().when(appointmentRepository.findByProviderAndDate(provider, date))
                .thenReturn(java.util.List.of());
        lenient().when(blockedDayRepository.existsByProviderAndDateAndEmployeeIsNull(provider, date))
                .thenReturn(false);
        lenient().when(blockedTimeRangeRepository.findByProviderAndDate(provider, date))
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

        ar.uba.fi.ingsoft1.product_example.catalog.CatalogService svc = buildService();
        // Aunque el servicio configure el sábado abierto, el local lo cierra:
        lenient().when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(svc))
                .thenReturn(java.util.List.of(buildSchedule(svc, 6, LocalTime.of(9, 0), LocalTime.of(18, 0))));
        stubEmptyEnvironment(svc, SABADO);

        java.util.List<String> slots = appointmentService.getAvailableSlotsForProvider(
                provider, 10L, SABADO, null, null);
        assertTrue(slots.isEmpty(), "esperaba lista vacía, fue: " + slots);
    }

    @Test
    void getAvailableSlots_servicioSeExtiendeMasQueLocal_recortaAlCierreDelLocal() {
        provider.setDiasAtencion("1");
        provider.setHorariosPorDia("{\"1\":\"09:00-18:00\"}"); // local cierra 18:00

        ar.uba.fi.ingsoft1.product_example.catalog.CatalogService svc = buildService();
        // Servicio configurado 09–22; local 09–18 → último slot reservable: 17:00.
        lenient().when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(svc))
                .thenReturn(java.util.List.of(buildSchedule(svc, 1, LocalTime.of(9, 0), LocalTime.of(22, 0))));
        stubEmptyEnvironment(svc, LUNES);

        java.util.List<String> slots = appointmentService.getAvailableSlotsForProvider(
                provider, 10L, LUNES, null, null);

        assertTrue(slots.contains("17:00"), "esperaba 17:00 incluido, fue: " + slots);
        assertTrue(slots.stream().noneMatch(s -> s.compareTo("18:00") >= 0),
                "esperaba sin slots >= 18:00, fue: " + slots);
    }

    @Test
    void getAvailableSlots_prestadorSinJornada_devuelveListaVacia() {
        // provider con todos los campos de jornada en null
        ar.uba.fi.ingsoft1.product_example.catalog.CatalogService svc = buildService();
        lenient().when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(svc))
                .thenReturn(java.util.List.of(buildSchedule(svc, 1, LocalTime.of(9, 0), LocalTime.of(18, 0))));
        stubEmptyEnvironment(svc, LUNES);

        java.util.List<String> slots = appointmentService.getAvailableSlotsForProvider(
                provider, 10L, LUNES, null, null);
        assertTrue(slots.isEmpty(), "esperaba [], fue: " + slots);
    }
}

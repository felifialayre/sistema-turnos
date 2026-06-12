package ar.uba.fi.ingsoft1.product_example.appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.availability.LocalScheduleService;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.Block;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.BlockRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.AppointmentBookingService;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.SlotHoldRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.AppointmentCancellationService;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.ClientCancellationCounterService;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.RefundCalculator;
import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import ar.uba.fi.ingsoft1.product_example.appointment.event.AppointmentBookedEvent;

import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.repository.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeAvailabilityConfigRepository;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.employee.entity.EmployeeAvailabilityConfig;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfig;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfigRepository;
import ar.uba.fi.ingsoft1.product_example.telegram.notification.TelegramNotificationService;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.repository.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;

@ExtendWith(MockitoExtension.class)
class AppointmentTelegramNotificationTest {

    @Mock private AppointmentRepository appointmentRepository;
    @Mock private BlockRepository blockRepository;
    @Mock private CatalogServiceRepository catalogServiceRepository;
    @Mock private ScheduleConfigRepository scheduleConfigRepository;
    @Mock private UserRepository userRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private EmployeeAvailabilityConfigRepository availabilityRepository;
    @Mock private SlotHoldRepository slotHoldRepository;
    @Mock private TelegramNotificationService telegramNotificationService;
    @Mock private ApplicationEventPublisher eventPublisher;

    @Mock private ClientCancellationCounterService cancellationCounterService;

    @Mock private CurrentUserResolver currentUserResolver;

    @org.mockito.Spy private LocalScheduleService localScheduleService = new LocalScheduleService();
    @org.mockito.Spy private RefundCalculator refundCalculator = new RefundCalculator();

    @InjectMocks
    private AppointmentCancellationService appointmentService;
    @InjectMocks
    private AppointmentBookingService bookingService;

    private User mockProvider;
    private CatalogService mockService;
    private Employee mockEmployee;
    private LocalDate futureDate;

    @BeforeEach
    void setUp() {
        mockProvider = new User();
        mockProvider.setId(1L);
        mockProvider.setUsername("prestador@test.com");
        mockProvider.setPublicBookingUrl("http://localhost:5173/reservar/prestador");
        // Jornada del local full-week para que estos tests no entren en el control nuevo.
        mockProvider.setDiasAtencion("1,2,3,4,5,6,7");
        mockProvider.setHorariosPorDia(
                "{\"1\":\"00:00-23:59\",\"2\":\"00:00-23:59\",\"3\":\"00:00-23:59\","
              + "\"4\":\"00:00-23:59\",\"5\":\"00:00-23:59\",\"6\":\"00:00-23:59\",\"7\":\"00:00-23:59\"}");

        mockService = new CatalogService();
        mockService.setId(10L);
        mockService.setName("Corte de pelo");
        mockService.setDurationMinutes(30);
        mockService.setPrice(new BigDecimal("1500"));
        mockService.setUser(mockProvider);
        mockService.setActive(true);
        mockService.setDepositRequired(false);

        mockEmployee = new Employee();
        mockEmployee.setId(100L);
        mockEmployee.setName("Carlos");
        mockEmployee.setUser(mockProvider);
        mockEmployee.setActive(true);
        mockEmployee.setDeleted(false);
        mockEmployee.setAssignedServices(new HashSet<>(List.of(mockService)));

        futureDate = LocalDate.now().plusDays(5);

        JwtUserDetails jwtUser = new JwtUserDetails("prestador@test.com", UserRole.ADMIN, "Peluqueria", "Prestador");
        Authentication authentication = mock(Authentication.class);
        lenient().when(authentication.getPrincipal()).thenReturn(jwtUser);
        SecurityContext securityContext = mock(SecurityContext.class);
        lenient().when(securityContext.getAuthentication()).thenReturn(authentication);
        SecurityContextHolder.setContext(securityContext);

        lenient().when(userRepository.findByUsername("prestador@test.com")).thenReturn(Optional.of(mockProvider));
        lenient().when(currentUserResolver.getCurrentUser()).thenReturn(mockProvider);
    }

    @Test
    void createAppointmentSendsTelegramConfirmationWhenChatIdProvided() {
        setupValidAppointmentCreation();

        AppointmentCreateDTO dto = new AppointmentCreateDTO(
                mockService.getId(),
                mockEmployee.getId(),
                futureDate,
                LocalTime.of(10, 0),
                "Juan",
                "Perez",
                "juan@test.com",
                "1234567890",
                null,
                123456789L, null, null, null, null
        );

        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(invocation -> {
            Appointment saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        bookingService.createAppointment(dto);

        verify(eventPublisher).publishEvent(org.mockito.ArgumentMatchers.argThat(
                e -> e instanceof AppointmentBookedEvent &&
                     Long.valueOf(123456789L).equals(((AppointmentBookedEvent) e).getAppointment().getClientTelegramChatId())));
    }

    @Test
    void createAppointmentPublishesBookedEventEvenWhenChatIdIsNull() {
        setupValidAppointmentCreation();

        AppointmentCreateDTO dto = new AppointmentCreateDTO(
                mockService.getId(),
                mockEmployee.getId(),
                futureDate,
                LocalTime.of(10, 0),
                "Juan",
                "Perez",
                "juan@test.com",
                "1234567890",
                null,
                null, null, null, null, null
        );

        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(invocation -> {
            Appointment saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        bookingService.createAppointment(dto);

        verify(eventPublisher).publishEvent(any(AppointmentBookedEvent.class));
    }

    @Test
    void createAppointmentStoresTelegramChatIdInAppointment() {
        setupValidAppointmentCreation();

        AppointmentCreateDTO dto = new AppointmentCreateDTO(
                mockService.getId(),
                mockEmployee.getId(),
                futureDate,
                LocalTime.of(10, 0),
                "Juan",
                "Perez",
                "juan@test.com",
                "1234567890",
                null,
                999888777L, null, null, null, null
        );

        ArgumentCaptor<Appointment> appointmentCaptor = ArgumentCaptor.forClass(Appointment.class);
        when(appointmentRepository.save(appointmentCaptor.capture())).thenAnswer(invocation -> {
            Appointment saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        bookingService.createAppointment(dto);

        Appointment savedAppointment = appointmentCaptor.getValue();
        assertThat(savedAppointment.getClientTelegramChatId()).isEqualTo(999888777L);
    }

    @Test
    void createAppointmentSucceedsAndPublishesEvent() {
        setupValidAppointmentCreation();

        AppointmentCreateDTO dto = new AppointmentCreateDTO(
                mockService.getId(),
                mockEmployee.getId(),
                futureDate,
                LocalTime.of(10, 0),
                "Juan",
                "Perez",
                "juan@test.com",
                "1234567890",
                null,
                123456789L, null, null, null, null
        );

        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(invocation -> {
            Appointment saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        assertDoesNotThrow(() -> bookingService.createAppointment(dto));
        verify(appointmentRepository).save(any(Appointment.class));
        verify(eventPublisher).publishEvent(any(AppointmentBookedEvent.class));
    }

    @Test
    void createPublicAppointmentPublishesBookedEvent() {
        setupValidAppointmentCreation();

        AppointmentCreateDTO dto = new AppointmentCreateDTO(
                mockService.getId(),
                mockEmployee.getId(),
                futureDate,
                LocalTime.of(11, 0),
                "Maria",
                "Garcia",
                "maria@test.com",
                "9876543210",
                null,
                555666777L, null, null, null, null
        );

        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(invocation -> {
            Appointment saved = invocation.getArgument(0);
            saved.setId(2L);
            return saved;
        });

        bookingService.createAppointmentForProvider(mockProvider, dto);

        verify(eventPublisher).publishEvent(org.mockito.ArgumentMatchers.argThat(
                e -> e instanceof AppointmentBookedEvent &&
                     Long.valueOf(555666777L).equals(((AppointmentBookedEvent) e).getAppointment().getClientTelegramChatId())));
    }

    @Test
    void cancelAppointmentNotifiesClientViaTelegram() {
        Appointment appointment = new Appointment();
        appointment.setId(10L);
        appointment.setProvider(mockProvider);
        appointment.setDate(futureDate);
        appointment.setStartTime(LocalTime.of(14, 0));
        appointment.setCancelled(false);
        appointment.setClientTelegramChatId(111222333L);

        when(appointmentRepository.findById(10L)).thenReturn(Optional.of(appointment));
        when(telegramNotificationService.sendCancellationNotice(eq(111222333L), eq(appointment), anyString()))
                .thenReturn(true);

        boolean notified = appointmentService.cancelAppointment(10L, true);

        assertTrue(notified);
        verify(telegramNotificationService).sendCancellationNotice(eq(111222333L), eq(appointment), anyString());
    }

    @Test
    void cancelAppointmentDoesNotNotifyWhenNotifyClientIsFalse() {
        Appointment appointment = new Appointment();
        appointment.setId(10L);
        appointment.setProvider(mockProvider);
        appointment.setDate(futureDate);
        appointment.setStartTime(LocalTime.of(14, 0));
        appointment.setCancelled(false);
        appointment.setClientTelegramChatId(111222333L);

        when(appointmentRepository.findById(10L)).thenReturn(Optional.of(appointment));

        boolean notified = appointmentService.cancelAppointment(10L, false);

        assertFalse(notified);
        verify(telegramNotificationService, never()).sendCancellationNotice(any(), any(), any());
    }

    @Test
    void cancelAppointmentDoesNotNotifyWhenNoTelegramChatId() {
        Appointment appointment = new Appointment();
        appointment.setId(10L);
        appointment.setProvider(mockProvider);
        appointment.setDate(futureDate);
        appointment.setStartTime(LocalTime.of(14, 0));
        appointment.setCancelled(false);
        appointment.setClientTelegramChatId(null);

        when(appointmentRepository.findById(10L)).thenReturn(Optional.of(appointment));

        boolean notified = appointmentService.cancelAppointment(10L, true);

        assertFalse(notified);
        verify(telegramNotificationService, never()).sendCancellationNotice(any(), any(), any());
    }

    @Test
    void cancelAppointmentReturnsFalseWhenTelegramFails() {
        Appointment appointment = new Appointment();
        appointment.setId(10L);
        appointment.setProvider(mockProvider);
        appointment.setDate(futureDate);
        appointment.setStartTime(LocalTime.of(14, 0));
        appointment.setCancelled(false);
        appointment.setClientTelegramChatId(111222333L);

        when(appointmentRepository.findById(10L)).thenReturn(Optional.of(appointment));
        doThrow(new RuntimeException("Telegram down"))
                .when(telegramNotificationService).sendCancellationNotice(anyLong(), any(), any());

        boolean notified = appointmentService.cancelAppointment(10L, true);

        assertFalse(notified);
        // Appointment should still be cancelled
        verify(appointmentRepository).save(any(Appointment.class));
    }

    @Test
    void cancelAppointmentPassesProviderBookingUrl() {
        mockProvider.setPublicBookingUrl("http://example.com/reservar/test-provider");

        Appointment appointment = new Appointment();
        appointment.setId(10L);
        appointment.setProvider(mockProvider);
        appointment.setDate(futureDate);
        appointment.setStartTime(LocalTime.of(14, 0));
        appointment.setCancelled(false);
        appointment.setClientTelegramChatId(111222333L);

        when(appointmentRepository.findById(10L)).thenReturn(Optional.of(appointment));
        when(telegramNotificationService.sendCancellationNotice(anyLong(), any(), anyString()))
                .thenReturn(true);

        appointmentService.cancelAppointment(10L, true);

        verify(telegramNotificationService).sendCancellationNotice(
                anyLong(),
                any(),
                eq("http://example.com/reservar/test-provider")
        );
    }

    private void setupValidAppointmentCreation() {
        lenient().when(catalogServiceRepository.findById(mockService.getId()))
                .thenReturn(Optional.of(mockService));
        lenient().when(employeeRepository.findById(mockEmployee.getId()))
                .thenReturn(Optional.of(mockEmployee));
        lenient().when(employeeRepository.findByUserAndActiveAndDeletedFalse(mockProvider, true))
                .thenReturn(List.of(mockEmployee));

        ScheduleConfig scheduleConfig = new ScheduleConfig();
        scheduleConfig.setDayOfWeek(futureDate.getDayOfWeek().getValue());
        scheduleConfig.setActive(true);
        scheduleConfig.setStartTime(LocalTime.of(8, 0));
        scheduleConfig.setEndTime(LocalTime.of(20, 0));
        scheduleConfig.setPauseMinutes(0);
        lenient().when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(mockService))
                .thenReturn(List.of(scheduleConfig));

        lenient().when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(mockProvider, futureDate))
                .thenReturn(false);
        lenient().when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployee(eq(mockProvider), eq(futureDate), any()))
                .thenReturn(false);

        lenient().when(blockRepository.findByProviderAndDate(mockProvider, futureDate))
                .thenReturn(Collections.emptyList());

        lenient().when(appointmentRepository.existsOverlappingEmployeeSlot(
                eq(mockProvider), eq(mockEmployee), eq(futureDate), any(), any()))
                .thenReturn(false);
        lenient().when(appointmentRepository.existsOverlappingProviderSlot(
                eq(mockProvider), eq(futureDate), any(), any()))
                .thenReturn(false);

        EmployeeAvailabilityConfig availabilityConfig = new EmployeeAvailabilityConfig();
        availabilityConfig.setDayOfWeek(futureDate.getDayOfWeek().getValue());
        availabilityConfig.setActive(true);
        availabilityConfig.setStartTime(LocalTime.of(8, 0));
        availabilityConfig.setEndTime(LocalTime.of(20, 0));
        lenient().when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(mockEmployee))
                .thenReturn(List.of(availabilityConfig));
        }
}
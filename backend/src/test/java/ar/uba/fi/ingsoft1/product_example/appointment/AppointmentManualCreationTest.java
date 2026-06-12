package ar.uba.fi.ingsoft1.product_example.appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.availability.LocalScheduleService;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.Block;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.BlockRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.AppointmentBookingService;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.SlotHoldRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.RefundCalculator;
import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.repository.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeAvailabilityConfigRepository;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.employee.entity.EmployeeAvailabilityConfig;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfig;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfigRepository;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.repository.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;

@ExtendWith(MockitoExtension.class)
public class AppointmentManualCreationTest {

    @Mock
    private AppointmentRepository appointmentRepository;
    @Mock
    private CatalogServiceRepository catalogServiceRepository;
    @Mock
    private EmployeeRepository employeeRepository;
    @Mock
    private EmployeeAvailabilityConfigRepository availabilityRepository;
    @Mock
    private ScheduleConfigRepository scheduleConfigRepository;
    @Mock
    private UserRepository userRepository;


    @Mock
    private BlockRepository blockRepository;

    @Mock
    private SlotHoldRepository slotHoldRepository;

    @Mock
    private CurrentUserResolver currentUserResolver;
    @Mock
    private ar.uba.fi.ingsoft1.product_example.payment.strategy.PaymentStrategyFactory paymentStrategyFactory;
    @Mock
    private org.springframework.context.ApplicationEventPublisher eventPublisher;

    @org.mockito.Spy private LocalScheduleService localScheduleService = new LocalScheduleService();
    @org.mockito.Spy private RefundCalculator refundCalculator = new RefundCalculator();

    @InjectMocks
    private AppointmentBookingService appointmentService;

    private User mockProvider;
    private CatalogService mockService;
    private Employee mockEmployee;
    private LocalDate futureDate;
    private LocalTime validTime;

    @BeforeEach
    void setUp() {
        futureDate = LocalDate.now().plusDays(7);
        validTime = LocalTime.of(10, 0);

        mockProvider = new User();
        mockProvider.setId(1L);
        mockProvider.setUsername("prestador@test.com");
        // Jornada del local full-week para que estos tests no entren en el control nuevo.
        mockProvider.setDiasAtencion("1,2,3,4,5,6,7");
        mockProvider.setHorariosPorDia(
                "{\"1\":\"00:00-23:59\",\"2\":\"00:00-23:59\",\"3\":\"00:00-23:59\","
              + "\"4\":\"00:00-23:59\",\"5\":\"00:00-23:59\",\"6\":\"00:00-23:59\",\"7\":\"00:00-23:59\"}");

        JwtUserDetails jwtUser = new JwtUserDetails("prestador@test.com", UserRole.ADMIN, "Peluquería", "Prestador de prueba");
        Authentication authentication = mock(Authentication.class);
        lenient().when(authentication.getPrincipal()).thenReturn(jwtUser);
        SecurityContext securityContext = mock(SecurityContext.class);
        lenient().when(securityContext.getAuthentication()).thenReturn(authentication);
        SecurityContextHolder.setContext(securityContext);

        lenient().when(userRepository.findByUsername("prestador@test.com")).thenReturn(Optional.of(mockProvider));
        lenient().when(currentUserResolver.getCurrentUser()).thenReturn(mockProvider);

        mockService = new CatalogService();
        mockService.setId(10L);
        mockService.setName("Corte");
        mockService.setDurationMinutes(30);
        mockService.setActive(true);
        mockService.setUser(mockProvider);

        mockEmployee = new Employee();
        mockEmployee.setId(100L);
        mockEmployee.setUser(mockProvider);
        mockEmployee.setActive(true);
        mockEmployee.setDeleted(false);
        HashSet<CatalogService> assignedServices = new HashSet<>();
        assignedServices.add(mockService);
        mockEmployee.setAssignedServices(assignedServices);

        EmployeeAvailabilityConfig config = new EmployeeAvailabilityConfig(
                1L, mockEmployee, futureDate.getDayOfWeek().getValue(), true,
                LocalTime.of(9, 0), LocalTime.of(18, 0), false, null, null
        );
        lenient().when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(mockEmployee))
                .thenReturn(List.of(config));

        ScheduleConfig scheduleConfig = new ScheduleConfig(
                1L, mockService, futureDate.getDayOfWeek().getValue(), true,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0
        );
        lenient().when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(mockService))
                .thenReturn(List.of(scheduleConfig));
    }

    @Test
    void createsManualAppointmentSuccessfully() {
        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(mockService));
        when(employeeRepository.findById(100L)).thenReturn(Optional.of(mockEmployee));
        
        when(appointmentRepository.existsOverlappingEmployeeSlot(
                eq(mockProvider), eq(mockEmployee), eq(futureDate), eq(validTime), any()
        )).thenReturn(false);
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployee(any(), any(), any())).thenReturn(false);
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(any(), any())).thenReturn(false);

        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(invocation -> {
            Appointment saved = invocation.getArgument(0);
            saved.setId(500L);
            return saved;
        });

        AppointmentCreateDTO dto = new AppointmentCreateDTO(
                10L, 100L, futureDate, validTime, 
                "Juan Perez", null, null, "1112345678", "Cliente sin email, pago en efectivo.", null, null, null, null, null
        );

        AppointmentDTO result = appointmentService.createAppointment(dto);

        assertNotNull(result);
        assertEquals("Juan Perez", result.clientName());
        assertEquals("1112345678", result.clientPhone());
        assertNull(result.clientEmail());
        assertEquals("Cliente sin email, pago en efectivo.", result.internalNote());
        
        verify(appointmentRepository, times(1)).save(any(Appointment.class));
    }

    @Test
    void failsToCreateAppointmentWithoutContactInfo() {
        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(mockService));

        AppointmentCreateDTO dto = new AppointmentCreateDTO(
                10L, 100L, futureDate, validTime, 
                "Juan Perez", null, null, null, "Nota", null, null, null, null, null
        );

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> {
            appointmentService.createAppointment(dto);
        });

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertTrue(exception.getReason().contains("email o un teléfono"));
    }

    @Test
    void failsWhenTimeSlotIsAlreadyOccupied() {
        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(mockService));
        when(employeeRepository.findById(100L)).thenReturn(Optional.of(mockEmployee));

        when(appointmentRepository.existsOverlappingEmployeeSlot(
                eq(mockProvider), eq(mockEmployee), eq(futureDate), eq(validTime), any()
        )).thenReturn(true);
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployee(any(), any(), any())).thenReturn(false);
        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(any(), any())).thenReturn(false);

        AppointmentCreateDTO dto = new AppointmentCreateDTO(
                10L, 100L, futureDate, validTime, 
                "Juan Perez", null, "juan@mail.com", null, null, null, null, null, null, null
        );

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> {
            appointmentService.createAppointment(dto);
        });

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertTrue(exception.getReason().contains("ocupado"));
    }

    @Test
    void failsWhenAppointmentIsOutsideEmployeeAvailability() {
        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(mockService));
        when(employeeRepository.findById(100L)).thenReturn(Optional.of(mockEmployee));

        EmployeeAvailabilityConfig config = new EmployeeAvailabilityConfig(
                1L, mockEmployee, futureDate.getDayOfWeek().getValue(), true,
                LocalTime.of(8, 0), LocalTime.of(10, 0), false, null, null
        );
        when(availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(mockEmployee))
                .thenReturn(List.of(config));

        AppointmentCreateDTO dto = new AppointmentCreateDTO(
                10L, 100L, futureDate, validTime, 
                "Juan Perez", null, "juan@mail.com", null, null, null, null, null, null, null
        );

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> {
            appointmentService.createAppointment(dto);
        });

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertTrue(exception.getReason().contains("disponibilidad del empleado"));
    }

    @Test
    void failsWhenAppointmentWithEmployeeIsOutsideWorkingHours() {
        LocalTime outsideWorkingHours = LocalTime.of(19, 0);

        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(mockService));

        AppointmentCreateDTO dto = new AppointmentCreateDTO(
                10L, 100L, futureDate, outsideWorkingHours,
                "Juan Perez", null, "juan@mail.com", null, null, null, null, null, null, null
        );

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> {
            appointmentService.createAppointment(dto);
        });

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertTrue(exception.getReason().contains("horario de atención"));
        verify(employeeRepository, never()).findById(any());
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void failsWhenAppointmentIsInThePast() {
        LocalDate pastDate = LocalDate.now().minusDays(1);
        
        AppointmentCreateDTO dto = new AppointmentCreateDTO(
                10L, 100L, pastDate, validTime, 
                "Juan Perez", null, "juan@mail.com", null, null, null, null, null, null, null
        );

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> {
            appointmentService.createAppointment(dto);
        });

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertTrue(exception.getReason().contains("en el pasado"));
        
        verify(catalogServiceRepository, never()).findById(any());
        verify(appointmentRepository, never()).save(any());
    }
}
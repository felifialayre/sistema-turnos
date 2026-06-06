package ar.uba.fi.ingsoft1.product_example.catalog;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.employee.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleService;
import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CatalogServiceDepositTest {

    @Mock
    private CatalogServiceRepository catalogServiceRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfigRepository scheduleConfigRepository;

    @Mock
    private ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository appointmentRepository;

    @Mock
    private ScheduleService scheduleService;

    private CatalogServiceService catalogServiceService;

    private User mockProvider;
    private CatalogService existingService;

    @BeforeEach
    void setUp() {
        catalogServiceService = new CatalogServiceService(catalogServiceRepository, userRepository, employeeRepository, scheduleConfigRepository, appointmentRepository, scheduleService);
        mockProvider = new User();
        mockProvider.setId(1L);
        mockProvider.setUsername("prestador@test.com");

        JwtUserDetails jwtUser = new JwtUserDetails("prestador@test.com", UserRole.ADMIN, "Peluquería", "Prestador de prueba");
        Authentication authentication = mock(Authentication.class);
        lenient().when(authentication.getPrincipal()).thenReturn(jwtUser);
        SecurityContext securityContext = mock(SecurityContext.class);
        lenient().when(securityContext.getAuthentication()).thenReturn(authentication);
        SecurityContextHolder.setContext(securityContext);

        lenient().when(userRepository.findByUsername("prestador@test.com")).thenReturn(Optional.of(mockProvider));

        existingService = new CatalogService();
        existingService.setId(10L);
        existingService.setName("Alisado");
        existingService.setDurationMinutes(120);
        existingService.setPrice(BigDecimal.valueOf(5000));
        existingService.setDepositRequired(false);
        existingService.setUser(mockProvider);
    }

    @Test
    void createServiceWithDepositConfiguredSuccessfully() {
        when(catalogServiceRepository.existsByNameIgnoreCaseAndUser("Balayage", mockProvider)).thenReturn(false);
        
        when(catalogServiceRepository.save(any(CatalogService.class))).thenAnswer(invocation -> {
            CatalogService saved = invocation.getArgument(0);
            saved.setId(11L);
            return saved;
        });

        CatalogServiceCreateDTO createDTO = new CatalogServiceCreateDTO(
                "Balayage", 180, BigDecimal.valueOf(10000),
                true, BigDecimal.valueOf(50), false, null
        );

        CatalogServiceDTO result = catalogServiceService.createService(createDTO);

        assertNotNull(result);
        assertEquals("Balayage", result.name());
        assertTrue(result.depositRequired(), "Service should require a deposit");
        
        assertEquals("50", result.depositPercentage(), "Deposit percentage should be 50%");
        assertFalse(result.depositRefundable(), "Deposit should not be refundable");
        
        verify(catalogServiceRepository, times(1)).save(any(CatalogService.class));
    }

    @Test
    void updateServiceToActivateDepositSuccessfully() {
        when(catalogServiceRepository.findByIdAndUser(10L, mockProvider))
                .thenReturn(Optional.of(existingService));
        when(catalogServiceRepository.save(any(CatalogService.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CatalogServiceUpdateDTO updateDTO = new CatalogServiceUpdateDTO(
                null, null, null, null,
                true, BigDecimal.valueOf(30), true, null
        );

        Optional<CatalogServiceDTO> result = catalogServiceService.updateService(10L, updateDTO);

        assertTrue(result.isPresent());
        assertTrue(result.get().depositRequired());
        
        assertEquals("30", result.get().depositPercentage());
        assertTrue(result.get().depositRefundable());
        
        verify(catalogServiceRepository, times(1)).save(existingService);
    }

    @Test
    void deactivateDepositOnExistingServiceSuccessfully() {
        existingService.setDepositRequired(true);
        existingService.setDepositPercentage(BigDecimal.valueOf(50));
        existingService.setDepositRefundable(true);

        when(catalogServiceRepository.findByIdAndUser(10L, mockProvider))
                .thenReturn(Optional.of(existingService));
        when(catalogServiceRepository.save(any(CatalogService.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CatalogServiceUpdateDTO updateDTO = new CatalogServiceUpdateDTO(
                null, null, null, null,
                false, null, null, null
        );

        Optional<CatalogServiceDTO> result = catalogServiceService.updateService(10L, updateDTO);

        assertTrue(result.isPresent());
        assertFalse(result.get().depositRequired(), "Deposit should have been disabled");
    }

    @Test
    void activateDepositWithoutPercentageThrowsError() {
        when(catalogServiceRepository.findByIdAndUser(10L, mockProvider))
                .thenReturn(Optional.of(existingService));

        CatalogServiceUpdateDTO updateDTO = new CatalogServiceUpdateDTO(
                null, null, null, null,
                true, null, false, null
        );

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> {
            catalogServiceService.updateService(10L, updateDTO);
        });

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertTrue(exception.getReason().contains("El porcentaje de seña es obligatorio"));
        
        verify(catalogServiceRepository, never()).save(any());
    }
}

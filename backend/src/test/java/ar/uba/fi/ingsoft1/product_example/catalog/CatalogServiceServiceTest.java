package ar.uba.fi.ingsoft1.product_example.catalog;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.employee.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfigRepository;
import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.UserRole;

class CatalogServiceServiceTest {

    private CatalogServiceRepository catalogServiceRepository;
    private UserRepository userRepository;
    private EmployeeRepository employeeRepository;
    private ScheduleConfigRepository scheduleConfigRepository;
    private ar.uba.fi.ingsoft1.product_example.schedule.ScheduleService scheduleService;
    private AppointmentRepository appointmentRepository;
    private CatalogServiceService catalogServiceService;

    private static final long ID = 1;
    private static final String NAME = "Corte";
    private static final Integer DURATION_MINUTES = 30;
    private static final BigDecimal PRICE = new BigDecimal("1200.50");
    private static final String ADMIN_EMAIL = "admin@prestador.com";
    private static final String USER_EMAIL  = "user@cliente.com";

    private User adminUser;
    private User regularUser;

    @BeforeEach
    void setup() {
        catalogServiceRepository = mock(CatalogServiceRepository.class);
        userRepository = mock(UserRepository.class);
        employeeRepository = mock(EmployeeRepository.class);
        scheduleConfigRepository = mock(ScheduleConfigRepository.class);
        scheduleService = mock(ar.uba.fi.ingsoft1.product_example.schedule.ScheduleService.class);
        appointmentRepository = mock(AppointmentRepository.class);

        adminUser   = new User(ADMIN_EMAIL, "password123", UserRole.ADMIN, "Juan", null, "Peluquería");
        regularUser = new User(USER_EMAIL, "password123", UserRole.USER, "Ana", null, "Cliente");

        when(userRepository.findByUsername(ADMIN_EMAIL)).thenReturn(Optional.of(adminUser));
        when(userRepository.findByUsername(USER_EMAIL)).thenReturn(Optional.of(regularUser));

        when(catalogServiceRepository.existsByNameIgnoreCaseAndUser(NAME, adminUser)).thenReturn(false);
        when(catalogServiceRepository.save(new CatalogService(NAME, DURATION_MINUTES, PRICE, adminUser)))
                .thenReturn(new CatalogService(ID, adminUser, NAME, DURATION_MINUTES, PRICE, true));
        when(employeeRepository.findFirstByUserAndProviderProfileTrueOrderByIdAsc(adminUser)).thenReturn(Optional.empty());

        mockSecurityContext(ADMIN_EMAIL, UserRole.ADMIN, "Peluquería", "Juan");

        catalogServiceService = new CatalogServiceService(catalogServiceRepository, userRepository, employeeRepository, scheduleConfigRepository, appointmentRepository, scheduleService);
    }

    private void mockSecurityContext(String email, UserRole role, String category, String displayName) {
        JwtUserDetails principal = new JwtUserDetails(email, role, category, displayName);
        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(principal);
        SecurityContext ctx = mock(SecurityContext.class);
        when(ctx.getAuthentication()).thenReturn(auth);
        SecurityContextHolder.setContext(ctx);
    }

    @Test
    void createWritesToDatabase() {
        var dto = new CatalogServiceCreateDTO(NAME, DURATION_MINUTES, PRICE, null, null, null, null);
        catalogServiceService.createService(dto);
        verify(catalogServiceRepository).save(new CatalogService(NAME, DURATION_MINUTES, PRICE, adminUser));
    }

    @Test
    void createReturnsExactPriceAsText() {
        var dto = new CatalogServiceCreateDTO(NAME, DURATION_MINUTES, PRICE, null, null, null, null);
        var response = catalogServiceService.createService(dto);
        assertEquals(new CatalogServiceDTO(ID, NAME, DURATION_MINUTES, "1200.50", true, false, null, null, null, null), response);
    }

    @Test
    void createThrowsConflictWhenNameAlreadyExistsForUser() {
        when(catalogServiceRepository.existsByNameIgnoreCaseAndUser(NAME, adminUser)).thenReturn(true);

        var ex = assertThrows(ResponseStatusException.class,
                () -> catalogServiceService.createService(new CatalogServiceCreateDTO(NAME, DURATION_MINUTES, PRICE, null, null, null, null)));

        assertEquals(409, ex.getStatusCode().value());
    }

    @Test
    void createThrowsConflictForDuplicateNameCaseInsensitive() {
        String nameLower = NAME.toLowerCase();
        when(catalogServiceRepository.existsByNameIgnoreCaseAndUser(nameLower, adminUser)).thenReturn(true);

        var ex = assertThrows(ResponseStatusException.class,
                () -> catalogServiceService.createService(new CatalogServiceCreateDTO(nameLower, DURATION_MINUTES, PRICE, null, null, null, null)));

        assertEquals(409, ex.getStatusCode().value());
    }

    @Test
    void createThrowsUnauthorizedWhenUserNotFound() {
        when(userRepository.findByUsername(ADMIN_EMAIL)).thenReturn(Optional.empty());

        var ex = assertThrows(ResponseStatusException.class,
                () -> catalogServiceService.createService(new CatalogServiceCreateDTO(NAME, DURATION_MINUTES, PRICE, null, null, null, null)));

        assertEquals(401, ex.getStatusCode().value());
    }

    @Test
    void createServiceWithDeposit_returnsDepositAmount() {
        var savedService = new CatalogService(ID, adminUser, NAME, DURATION_MINUTES, PRICE, true);
        savedService.setDepositRequired(true);
        savedService.setDepositPercentage(new BigDecimal("50.00"));
        savedService.setDepositRefundable(false);
        when(catalogServiceRepository.save(any(CatalogService.class))).thenReturn(savedService);

        var dto = new CatalogServiceCreateDTO(NAME, DURATION_MINUTES, PRICE, true, new BigDecimal("50.00"), false, null);
        var response = catalogServiceService.createService(dto);

        assertTrue(response.depositRequired());
        assertEquals("50.00", response.depositPercentage());
        assertFalse(response.depositRefundable());
        assertEquals("600.25", response.depositAmount());
    }

    @Test
    void createServiceWithoutDeposit_depositAmountIsNull() {
        var dto = new CatalogServiceCreateDTO(NAME, DURATION_MINUTES, PRICE, null, null, null, null);
        var response = catalogServiceService.createService(dto);

        assertFalse(response.depositRequired());
        assertNull(response.depositAmount());
    }

    @Test
    void adminGetServiceByIdReturnsOwnService() {
        var service = new CatalogService(ID, adminUser, NAME, DURATION_MINUTES, PRICE, true);
        when(catalogServiceRepository.findByIdAndUser(ID, adminUser)).thenReturn(Optional.of(service));

        var result = catalogServiceService.getServiceById(ID);

        assertTrue(result.isPresent());
        assertEquals(NAME, result.get().name());
        verify(catalogServiceRepository).findByIdAndUser(ID, adminUser);
    }

    @Test
    void adminGetServiceByIdReturnsEmptyWhenNotOwned() {
        when(catalogServiceRepository.findByIdAndUser(ID, adminUser)).thenReturn(Optional.empty());

        assertTrue(catalogServiceService.getServiceById(ID).isEmpty());
    }

    @Test
    void userGetServiceByIdReturnsActiveService() {
        mockSecurityContext(USER_EMAIL, UserRole.USER, "Cliente", "Ana");

        var service = new CatalogService(ID, adminUser, NAME, DURATION_MINUTES, PRICE, true);
        when(catalogServiceRepository.findByIdAndActive(ID, true)).thenReturn(Optional.of(service));

        var result = catalogServiceService.getServiceById(ID);

        assertTrue(result.isPresent());
        verify(catalogServiceRepository).findByIdAndActive(ID, true);
    }

    @Test
    void userGetServiceByIdReturnsEmptyForInactiveService() {
        mockSecurityContext(USER_EMAIL, UserRole.USER, "Cliente", "Ana");
        when(catalogServiceRepository.findByIdAndActive(ID, true)).thenReturn(Optional.empty());

        assertTrue(catalogServiceService.getServiceById(ID).isEmpty());
    }

    @Test
    void adminGetServicesNoFilterReturnsOwnServices() {
        var s1 = new CatalogService(1L, adminUser, "Corte", 30, new BigDecimal("1200"), true);
        var s2 = new CatalogService(2L, adminUser, "Tinte", 60, new BigDecimal("2500"), false);
        when(catalogServiceRepository.findByUser(adminUser)).thenReturn(List.of(s1, s2));

        var result = catalogServiceService.getServices(new CatalogServiceSearchDTO(Optional.empty(), 0, 10, Optional.empty()));

        assertEquals(2, result.content().size());
        verify(catalogServiceRepository).findByUser(adminUser);
    }

    @Test
    void adminGetServicesFilteredByActiveTrue() {
        var s1 = new CatalogService(1L, adminUser, "Corte", 30, new BigDecimal("1200"), true);
        when(catalogServiceRepository.findByUserAndActive(adminUser, true)).thenReturn(List.of(s1));

        var result = catalogServiceService.getServices(new CatalogServiceSearchDTO(Optional.of(true), 0, 10, Optional.empty()));

        assertEquals(1, result.content().size());
        assertTrue(result.content().get(0).active());
        verify(catalogServiceRepository).findByUserAndActive(adminUser, true);
    }

    @Test
    void adminGetServicesFilteredByActiveFalse() {
        var s2 = new CatalogService(2L, adminUser, "Tinte", 60, new BigDecimal("2500"), false);
        when(catalogServiceRepository.findByUserAndActive(adminUser, false)).thenReturn(List.of(s2));

        var result = catalogServiceService.getServices(new CatalogServiceSearchDTO(Optional.of(false), 0, 10, Optional.empty()));

        assertEquals(1, result.content().size());
        assertFalse(result.content().get(0).active());
    }

    @Test
    void adminGetServicesReturnsEmptyList() {
        when(catalogServiceRepository.findByUser(adminUser)).thenReturn(List.of());

        var result = catalogServiceService.getServices(new CatalogServiceSearchDTO(Optional.empty(), 0, 10, Optional.empty()));

        assertTrue(result.content().isEmpty());
    }

    @Test
    void userGetServicesAlwaysReturnsOnlyActive() {
        mockSecurityContext(USER_EMAIL, UserRole.USER, "Cliente", "Ana");

        var active = new CatalogService(1L, adminUser, "Corte", 30, new BigDecimal("1200"), true);
        when(catalogServiceRepository.findByActive(true)).thenReturn(List.of(active));

        var result = catalogServiceService.getServices(new CatalogServiceSearchDTO(Optional.empty(), 0, 10, Optional.empty()));

        assertEquals(1, result.content().size());
        verify(catalogServiceRepository).findByActive(true);
    }

    @Test
    void deactivateKeepsServiceAndMarksItInactive() {
        var service = new CatalogService(ID, adminUser, NAME, DURATION_MINUTES, PRICE, true);
        when(catalogServiceRepository.findByIdAndUser(ID, adminUser)).thenReturn(Optional.of(service));

        var saved = new CatalogService(ID, adminUser, NAME, DURATION_MINUTES, PRICE, false);
        when(catalogServiceRepository.save(saved)).thenReturn(saved);

        var response = catalogServiceService.updateService(ID,
                new CatalogServiceUpdateDTO(null, null, null, false, null, null, null, null));

        assertFalse(response.orElseThrow().active());
        verify(catalogServiceRepository).save(saved);
    }

    @Test
    void updateServiceNameOnly() {
        var service = new CatalogService(ID, adminUser, NAME, DURATION_MINUTES, PRICE, true);
        when(catalogServiceRepository.findByIdAndUser(ID, adminUser)).thenReturn(Optional.of(service));

        var updated = new CatalogService(ID, adminUser, "Corte premium", DURATION_MINUTES, PRICE, true);
        when(catalogServiceRepository.save(updated)).thenReturn(updated);

        var response = catalogServiceService.updateService(ID,
                new CatalogServiceUpdateDTO("Corte premium", null, null, null, null, null, null, null));

        assertEquals("Corte premium", response.orElseThrow().name());
    }

    @Test
    void updateServicePriceOnly() {
        var service = new CatalogService(ID, adminUser, NAME, DURATION_MINUTES, PRICE, true);
        when(catalogServiceRepository.findByIdAndUser(ID, adminUser)).thenReturn(Optional.of(service));

        BigDecimal newPrice = new BigDecimal("1500.00");
        var updated = new CatalogService(ID, adminUser, NAME, DURATION_MINUTES, newPrice, true);
        when(catalogServiceRepository.save(updated)).thenReturn(updated);

        var response = catalogServiceService.updateService(ID,
                new CatalogServiceUpdateDTO(null, null, newPrice, null, null, null, null, null));

        assertEquals("1500.00", response.orElseThrow().price());
    }

    @Test
    void updateServiceDurationMinutes() {
        var service = new CatalogService(ID, adminUser, NAME, DURATION_MINUTES, PRICE, true);
        when(catalogServiceRepository.findByIdAndUser(ID, adminUser)).thenReturn(Optional.of(service));

        var updated = new CatalogService(ID, adminUser, NAME, 60, PRICE, true);
        when(catalogServiceRepository.save(updated)).thenReturn(updated);

        var response = catalogServiceService.updateService(ID,
                new CatalogServiceUpdateDTO(null, 60, null, null, null, null, null, null));

        assertEquals(60, response.orElseThrow().durationMinutes());
    }

    @Test
    void updateServiceReturnsEmptyWhenServiceNotOwnedByUser() {
        when(catalogServiceRepository.findByIdAndUser(ID, adminUser)).thenReturn(Optional.empty());

        var response = catalogServiceService.updateService(ID,
                new CatalogServiceUpdateDTO(null, null, null, false, null, null, null, null));

        assertTrue(response.isEmpty());
    }

    @Test
    void reactivateInactiveService() {
        var inactive = new CatalogService(ID, adminUser, NAME, DURATION_MINUTES, PRICE, false);
        when(catalogServiceRepository.findByIdAndUser(ID, adminUser)).thenReturn(Optional.of(inactive));

        var reactivated = new CatalogService(ID, adminUser, NAME, DURATION_MINUTES, PRICE, true);
        when(catalogServiceRepository.save(reactivated)).thenReturn(reactivated);

        var response = catalogServiceService.updateService(ID,
                new CatalogServiceUpdateDTO(null, null, null, true, null, null, null, null));

        assertTrue(response.orElseThrow().active());
    }

    @Test
    void updateServiceEnablingDeposit_returnsDepositAmount() {
        var service = new CatalogService(ID, adminUser, NAME, DURATION_MINUTES, PRICE, true);
        when(catalogServiceRepository.findByIdAndUser(ID, adminUser)).thenReturn(Optional.of(service));

        var savedService = new CatalogService(ID, adminUser, NAME, DURATION_MINUTES, PRICE, true);
        savedService.setDepositRequired(true);
        savedService.setDepositPercentage(new BigDecimal("30.00"));
        savedService.setDepositRefundable(true);
        when(catalogServiceRepository.save(any(CatalogService.class))).thenReturn(savedService);

        var response = catalogServiceService.updateService(ID,
                new CatalogServiceUpdateDTO(null, null, null, null, true, new BigDecimal("30.00"), true, null));

        assertTrue(response.orElseThrow().depositRequired());
        assertNotNull(response.orElseThrow().depositAmount());
    }

    @Test
    void updateServiceWithDepositRequiredButNoPercentage_throwsBadRequest() {
        var service = new CatalogService(ID, adminUser, NAME, DURATION_MINUTES, PRICE, true);
        when(catalogServiceRepository.findByIdAndUser(ID, adminUser)).thenReturn(Optional.of(service));

        var ex = assertThrows(ResponseStatusException.class,
                () -> catalogServiceService.updateService(ID,
                        new CatalogServiceUpdateDTO(null, null, null, null, true, null, null, null)));

        assertEquals(400, ex.getStatusCode().value());
    }

    @Test
    void updateServiceDisablingDeposit_clearsDepositFields() {
        var service = new CatalogService(ID, adminUser, NAME, DURATION_MINUTES, PRICE, true);
        service.setDepositRequired(true);
        service.setDepositPercentage(new BigDecimal("50.00"));
        service.setDepositRefundable(false);
        when(catalogServiceRepository.findByIdAndUser(ID, adminUser)).thenReturn(Optional.of(service));

        var savedService = new CatalogService(ID, adminUser, NAME, DURATION_MINUTES, PRICE, true);
        when(catalogServiceRepository.save(any(CatalogService.class))).thenReturn(savedService);

        var response = catalogServiceService.updateService(ID,
                new CatalogServiceUpdateDTO(null, null, null, null, false, null, null, null));

        assertFalse(response.orElseThrow().depositRequired());
        assertNull(response.orElseThrow().depositAmount());
    }

    @Test
    void deleteServiceSuccessfully() {
        var service = new CatalogService(ID, adminUser, NAME, DURATION_MINUTES, PRICE, true);
        when(catalogServiceRepository.findByIdAndUser(ID, adminUser)).thenReturn(Optional.of(service));
        when(appointmentRepository.findByCatalogServiceAndCancelledTrue(service)).thenReturn(java.util.List.of());

        catalogServiceService.deleteService(ID);

        verify(catalogServiceRepository).delete(service);
    }

    @Test
    void deleteServiceThrowsNotFoundWhenNotOwned() {
        when(catalogServiceRepository.findByIdAndUser(ID, adminUser)).thenReturn(Optional.empty());

        var ex = assertThrows(ResponseStatusException.class,
                () -> catalogServiceService.deleteService(ID));

        assertEquals(404, ex.getStatusCode().value());
    }
}
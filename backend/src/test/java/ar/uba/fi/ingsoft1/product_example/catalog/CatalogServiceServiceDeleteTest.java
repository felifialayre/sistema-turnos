package ar.uba.fi.ingsoft1.product_example.catalog;

import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.employee.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleConfigRepository;
import ar.uba.fi.ingsoft1.product_example.schedule.ScheduleService;
import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CatalogServiceServiceDeleteTest {

    private CatalogServiceRepository catalogServiceRepository;
    private UserRepository userRepository;
    private EmployeeRepository employeeRepository;
    private ScheduleConfigRepository scheduleConfigRepository;
    private ScheduleService scheduleService;
    private AppointmentRepository appointmentRepository;
    private CatalogServiceService service;

    private User admin;
    private CatalogService cs;

    @BeforeEach
    void setUp() {
        catalogServiceRepository = mock(CatalogServiceRepository.class);
        userRepository = mock(UserRepository.class);
        employeeRepository = mock(EmployeeRepository.class);
        scheduleConfigRepository = mock(ScheduleConfigRepository.class);
        scheduleService = mock(ScheduleService.class);
        appointmentRepository = mock(AppointmentRepository.class);

        service = new CatalogServiceService(catalogServiceRepository, userRepository, employeeRepository,
                scheduleConfigRepository, appointmentRepository, scheduleService);

        admin = new User("admin@test.com", "hash", UserRole.ADMIN, "A", "B", "rubro");
        admin.setId(1L);

        cs = new CatalogService();
        cs.setId(10L);
        cs.setName("Corte");
        cs.setUser(admin);
        cs.setActive(true);
        cs.setDurationMinutes(30);
        cs.setPrice(new BigDecimal("1000"));
        cs.setDepositRequired(false);

        JwtUserDetails details = new JwtUserDetails("admin@test.com", UserRole.ADMIN, "rubro", "A");
        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(details);
        SecurityContext ctx = mock(SecurityContext.class);
        when(ctx.getAuthentication()).thenReturn(auth);
        SecurityContextHolder.setContext(ctx);

        when(userRepository.findByUsername("admin@test.com")).thenReturn(Optional.of(admin));
        when(catalogServiceRepository.findByIdAndUser(10L, admin)).thenReturn(Optional.of(cs));
        when(employeeRepository.findAll()).thenReturn(List.of());
        when(scheduleConfigRepository.findByCatalogServiceOrderByDayOfWeekAsc(cs)).thenReturn(List.of());
    }

    @Test
    void deleteService_withCancelledAppointments_succeedsAndDetachesThem() {
        Appointment cancelledAppt = new Appointment();
        cancelledAppt.setId(50L);
        cancelledAppt.setCatalogService(cs);
        cancelledAppt.setCancelled(true);

        when(appointmentRepository.findByCatalogServiceAndCancelledTrue(cs)).thenReturn(List.of(cancelledAppt));

        assertDoesNotThrow(() -> service.deleteService(10L));

        assertNull(cancelledAppt.getCatalogService());
        verify(appointmentRepository).saveAll(anyList());
        verify(catalogServiceRepository).delete(cs);
    }

    @Test
    void deleteService_withActiveAppointmentsTriggersFkViolationReturns409() {
        when(appointmentRepository.findByCatalogServiceAndCancelledTrue(cs)).thenReturn(List.of());
        doThrow(new DataIntegrityViolationException("fk violation"))
                .when(catalogServiceRepository).delete(cs);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.deleteService(10L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void updateService_changesDepositPercentageAndPersists() {
        cs.setDepositRequired(true);
        cs.setDepositPercentage(new BigDecimal("20"));

        CatalogServiceUpdateDTO update = new CatalogServiceUpdateDTO(
                null, null, null, null, true, new BigDecimal("30"), null, null);
        when(catalogServiceRepository.save(cs)).thenReturn(cs);

        service.updateService(10L, update);

        assertEquals(new BigDecimal("30"), cs.getDepositPercentage());
        verify(catalogServiceRepository).save(cs);
    }
}

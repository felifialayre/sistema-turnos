package ar.uba.fi.ingsoft1.product_example.appointment.booking;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentService;
import ar.uba.fi.ingsoft1.product_example.appointment.availability.SlotAvailabilityService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.repository.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;

@ExtendWith(MockitoExtension.class)
class SlotHoldServiceTest {

    @Mock private SlotHoldRepository slotHoldRepository;
    @Mock private CatalogServiceRepository catalogServiceRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private AppointmentService appointmentService;
    @Mock private SlotAvailabilityService slotAvailabilityService;

    private SlotHoldService slotHoldService;

    private User provider;
    private User otherProvider;
    private CatalogService service;
    private Employee employee;
    private LocalDate date;

    @BeforeEach
    void setUp() {
        slotHoldService = new SlotHoldService(
                slotHoldRepository, catalogServiceRepository, employeeRepository, appointmentService, slotAvailabilityService);
        ReflectionTestUtils.setField(slotHoldService, "holdMinutes", 10);

        provider = new User();
        provider.setId(1L);

        otherProvider = new User();
        otherProvider.setId(99L);

        service = new CatalogService();
        service.setId(10L);
        service.setDurationMinutes(30);
        service.setUser(provider);

        employee = new Employee();
        employee.setId(100L);
        employee.setUser(provider);

        date = LocalDate.now().plusDays(3);
    }

    void createHold_reservesAvailableSlotForTenMinutes() {
        SlotHoldCreateDTO dto = new SlotHoldCreateDTO(10L, null, date, LocalTime.of(10, 0));
        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(service));
        when(slotAvailabilityService.getAvailableSlotsForProvider(provider, 10L, date, null))
                .thenReturn(List.of("10:00", "10:30"));
        when(appointmentService.resolveEmployeeForHold(provider, service, date, LocalTime.of(10, 0)))
                .thenReturn(employee);
        when(slotHoldRepository.save(any(SlotHold.class))).thenAnswer(i -> i.getArgument(0));

        LocalDateTime before = LocalDateTime.now();
        SlotHoldDTO result = slotHoldService.createHold(provider, dto);

        ArgumentCaptor<SlotHold> captor = ArgumentCaptor.forClass(SlotHold.class);
        verify(slotHoldRepository).save(captor.capture());
        SlotHold saved = captor.getValue();

        assertNotNull(saved.getToken());
        assertEquals(employee, saved.getEmployee());
        assertEquals(LocalTime.of(10, 30), saved.getEndTime());
        assertFalse(saved.getExpiresAt().isBefore(before.plusMinutes(10)));
        assertEquals(100L, result.employeeId());
        assertEquals(saved.getToken(), result.token());
    }

    @Test
    void createHold_pinsExplicitlyChosenEmployee() {
        SlotHoldCreateDTO dto = new SlotHoldCreateDTO(10L, 100L, date, LocalTime.of(9, 0));
        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(service));
        when(slotAvailabilityService.getAvailableSlotsForProvider(provider, 10L, date, 100L))
                .thenReturn(List.of("09:00"));
        when(employeeRepository.findById(100L)).thenReturn(Optional.of(employee));
        when(slotHoldRepository.save(any(SlotHold.class))).thenAnswer(i -> i.getArgument(0));

        SlotHoldDTO result = slotHoldService.createHold(provider, dto);

        assertEquals(100L, result.employeeId());
        verify(appointmentService, never()).resolveEmployeeForHold(any(), any(), any(), any());
    }

    @Test
    void createHold_rejectsSlotThatIsNoLongerAvailable() {
        SlotHoldCreateDTO dto = new SlotHoldCreateDTO(10L, null, date, LocalTime.of(10, 0));
        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(service));
        when(slotAvailabilityService.getAvailableSlotsForProvider(provider, 10L, date, null))
                .thenReturn(List.of("11:00"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> slotHoldService.createHold(provider, dto));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(slotHoldRepository, never()).save(any());
    }

    @Test
    void getActiveHold_returnsLiveHold() {
        SlotHold hold = liveHold();
        when(slotHoldRepository.findByToken("tok")).thenReturn(Optional.of(hold));

        SlotHoldDTO result = slotHoldService.getActiveHold("tok");

        assertEquals("tok", result.token());
        verify(slotHoldRepository, never()).delete(any());
    }

    @Test
    void getActiveHold_purgesAndReportsExpiredHold() {
        SlotHold hold = liveHold();
        hold.setExpiresAt(LocalDateTime.now().minusMinutes(1));
        when(slotHoldRepository.findByToken("tok")).thenReturn(Optional.of(hold));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> slotHoldService.getActiveHold("tok"));

        assertEquals(HttpStatus.GONE, ex.getStatusCode());
        verify(slotHoldRepository).delete(hold);
    }

    @Test
    void releaseHold_deletesWhenPresent() {
        SlotHold hold = liveHold();
        when(slotHoldRepository.findByToken("tok")).thenReturn(Optional.of(hold));

        slotHoldService.releaseHold("tok");

        verify(slotHoldRepository).delete(hold);
    }

    @Test
    void purgeExpiredHolds_deletesExpiredOnes() {
        slotHoldService.purgeExpiredHolds();
        verify(slotHoldRepository).deleteByExpiresAtBefore(any(LocalDateTime.class));
    }

    @Test
    void createHold_serviceFromAnotherProviderReturns404() {
        service.setUser(otherProvider);
        SlotHoldCreateDTO dto = new SlotHoldCreateDTO(10L, null, date, LocalTime.of(10, 0));
        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(service));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> slotHoldService.createHold(provider, dto));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void createHold_employeeFromAnotherProviderReturns404() {
        Employee foreignEmployee = new Employee();
        foreignEmployee.setId(100L);
        foreignEmployee.setUser(otherProvider);

        SlotHoldCreateDTO dto = new SlotHoldCreateDTO(10L, 100L, date, LocalTime.of(9, 0));
        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(service));
        when(slotAvailabilityService.getAvailableSlotsForProvider(provider, 10L, date, 100L))
                .thenReturn(List.of("09:00"));
        when(employeeRepository.findById(100L)).thenReturn(Optional.of(foreignEmployee));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> slotHoldService.createHold(provider, dto));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void getActiveHold_tokenDoesNotExistReturns410() {
        when(slotHoldRepository.findByToken("missing")).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> slotHoldService.getActiveHold("missing"));
        assertEquals(HttpStatus.GONE, ex.getStatusCode());
    }

    @Test
    void releaseHold_nonExistentTokenDoesNotThrow() {
        when(slotHoldRepository.findByToken("missing")).thenReturn(Optional.empty());

        assertDoesNotThrow(() -> slotHoldService.releaseHold("missing"));
        verify(slotHoldRepository, never()).delete(any());
    }

    @Test
    void createHold_withoutEmployeeIdAutoAssignsViaService() {
        Employee assigned = new Employee();
        assigned.setId(55L);
        assigned.setUser(provider);

        SlotHoldCreateDTO dto = new SlotHoldCreateDTO(10L, null, date, LocalTime.of(10, 0));
        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(service));
        when(slotAvailabilityService.getAvailableSlotsForProvider(provider, 10L, date, null))
                .thenReturn(List.of("10:00"));
        when(appointmentService.resolveEmployeeForHold(provider, service, date, LocalTime.of(10, 0)))
                .thenReturn(assigned);
        when(slotHoldRepository.save(any(SlotHold.class))).thenAnswer(i -> i.getArgument(0));

        SlotHoldDTO result = slotHoldService.createHold(provider, dto);
        assertEquals(55L, result.employeeId());
        verify(appointmentService).resolveEmployeeForHold(provider, service, date, LocalTime.of(10, 0));
    }


    @Test
    void findActiveHolds_returnsHoldsForProviderAndDate() {
        LocalDateTime now = LocalDateTime.now();
        SlotHold h1 = new SlotHold(provider, employee, service, date,
                LocalTime.of(10, 0), LocalTime.of(10, 30), "t1", now.plusMinutes(5), now);
        SlotHold h2 = new SlotHold(provider, null, service, date,
                LocalTime.of(11, 0), LocalTime.of(11, 30), "t2", now.plusMinutes(5), now);
        when(slotHoldRepository.findByProviderAndDateAndExpiresAtAfter(eq(provider), eq(date), any(LocalDateTime.class)))
                .thenReturn(List.of(h1, h2));

        List<SlotHold> result = slotHoldService.findActiveHolds(provider, date, null);

        assertEquals(2, result.size());
        assertEquals("t1", result.get(0).getToken());
        assertEquals("t2", result.get(1).getToken());
    }

    @Test
    void findActiveHolds_excludesHoldMatchingExcludeToken() {
        LocalDateTime now = LocalDateTime.now();
        SlotHold keep = new SlotHold(provider, employee, service, date,
                LocalTime.of(10, 0), LocalTime.of(10, 30), "keep", now.plusMinutes(5), now);
        SlotHold drop = new SlotHold(provider, null, service, date,
                LocalTime.of(11, 0), LocalTime.of(11, 30), "drop", now.plusMinutes(5), now);
        when(slotHoldRepository.findByProviderAndDateAndExpiresAtAfter(eq(provider), eq(date), any(LocalDateTime.class)))
                .thenReturn(List.of(keep, drop));

        List<SlotHold> result = slotHoldService.findActiveHolds(provider, date, "drop");

        assertEquals(1, result.size());
        assertEquals("keep", result.get(0).getToken());
    }

    @Test
    void findActiveHolds_nullExcludeTokenKeepsAll() {
        LocalDateTime now = LocalDateTime.now();
        SlotHold h1 = new SlotHold(provider, employee, service, date,
                LocalTime.of(10, 0), LocalTime.of(10, 30), "a", now.plusMinutes(5), now);
        when(slotHoldRepository.findByProviderAndDateAndExpiresAtAfter(eq(provider), eq(date), any(LocalDateTime.class)))
                .thenReturn(List.of(h1));

        List<SlotHold> result = slotHoldService.findActiveHolds(provider, date, null);

        assertEquals(1, result.size());
    }

    @Test
    void findActiveHolds_emptyWhenNoHolds() {
        when(slotHoldRepository.findByProviderAndDateAndExpiresAtAfter(eq(provider), eq(date), any(LocalDateTime.class)))
                .thenReturn(List.of());

        List<SlotHold> result = slotHoldService.findActiveHolds(provider, date, null);

        assertEquals(0, result.size());
    }

    @Test
    void filterHoldsByEmployee_nullEmployeeIdKeepsOnlyHoldsWithoutEmployee() {
        LocalDateTime now = LocalDateTime.now();
        SlotHold withEmp = new SlotHold(provider, employee, service, date,
                LocalTime.of(10, 0), LocalTime.of(10, 30), "we", now.plusMinutes(5), now);
        SlotHold noEmp = new SlotHold(provider, null, service, date,
                LocalTime.of(11, 0), LocalTime.of(11, 30), "ne", now.plusMinutes(5), now);

        List<SlotHold> result = slotHoldService.filterHoldsByEmployee(List.of(withEmp, noEmp), null);

        assertEquals(1, result.size());
        assertEquals("ne", result.get(0).getToken());
    }

    @Test
    void filterHoldsByEmployee_specificEmployeeIdReturnsMatchingHolds() {
        LocalDateTime now = LocalDateTime.now();
        Employee otherEmp = new Employee();
        otherEmp.setId(200L);
        SlotHold match = new SlotHold(provider, employee, service, date,
                LocalTime.of(10, 0), LocalTime.of(10, 30), "m", now.plusMinutes(5), now);
        SlotHold otherEmpHold = new SlotHold(provider, otherEmp, service, date,
                LocalTime.of(11, 0), LocalTime.of(11, 30), "o", now.plusMinutes(5), now);

        List<SlotHold> result = slotHoldService.filterHoldsByEmployee(List.of(match, otherEmpHold), 100L);

        assertEquals(1, result.size());
        assertEquals("m", result.get(0).getToken());
    }

    @Test
    void filterHoldsByEmployee_specificEmployeeIdExcludesHoldsWithoutEmployee() {
        LocalDateTime now = LocalDateTime.now();
        SlotHold withEmp = new SlotHold(provider, employee, service, date,
                LocalTime.of(10, 0), LocalTime.of(10, 30), "we", now.plusMinutes(5), now);
        SlotHold noEmp = new SlotHold(provider, null, service, date,
                LocalTime.of(11, 0), LocalTime.of(11, 30), "ne", now.plusMinutes(5), now);

        List<SlotHold> result = slotHoldService.filterHoldsByEmployee(List.of(withEmp, noEmp), 100L);

        assertEquals(1, result.size());
        assertEquals("we", result.get(0).getToken());
    }

    private SlotHold liveHold() {
        LocalDateTime now = LocalDateTime.now();
        return new SlotHold(provider, employee, service, date,
                LocalTime.of(10, 0), LocalTime.of(10, 30), "tok", now.plusMinutes(10), now);
    }
}
package ar.uba.fi.ingsoft1.product_example.appointment;

import ar.uba.fi.ingsoft1.product_example.catalog.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.employee.Employee;
import ar.uba.fi.ingsoft1.product_example.employee.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SlotHoldServiceTest {

    @Mock private SlotHoldRepository slotHoldRepository;
    @Mock private CatalogServiceRepository catalogServiceRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private AppointmentService appointmentService;

    private SlotHoldService slotHoldService;

    private User provider;
    private CatalogService service;
    private Employee employee;
    private LocalDate date;

    @BeforeEach
    void setUp() {
        slotHoldService = new SlotHoldService(
                slotHoldRepository, catalogServiceRepository, employeeRepository, appointmentService);
        ReflectionTestUtils.setField(slotHoldService, "holdMinutes", 10);

        provider = new User();
        provider.setId(1L);

        service = new CatalogService();
        service.setId(10L);
        service.setDurationMinutes(30);
        service.setUser(provider);

        employee = new Employee();
        employee.setId(100L);
        employee.setUser(provider);

        date = LocalDate.now().plusDays(3);
    }

    @Test
    void createHold_reservesAvailableSlotForTenMinutes() {
        SlotHoldCreateDTO dto = new SlotHoldCreateDTO(10L, null, date, LocalTime.of(10, 0));
        when(catalogServiceRepository.findById(10L)).thenReturn(Optional.of(service));
        when(appointmentService.getAvailableSlotsForProvider(provider, 10L, date, null))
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
        when(appointmentService.getAvailableSlotsForProvider(provider, 10L, date, 100L))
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
        when(appointmentService.getAvailableSlotsForProvider(provider, 10L, date, null))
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

    private SlotHold liveHold() {
        LocalDateTime now = LocalDateTime.now();
        return new SlotHold(provider, employee, service, date,
                LocalTime.of(10, 0), LocalTime.of(10, 30), "tok", now.plusMinutes(10), now);
    }
}

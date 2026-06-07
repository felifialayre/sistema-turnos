package ar.uba.fi.ingsoft1.product_example.appointment.blocking.timerange;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentService;
import ar.uba.fi.ingsoft1.product_example.appointment.blocking.day.BlockedDayRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.booking.SlotHoldRepository;
import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.repository.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AppointmentBlockTimeRangeTest {

    private static final ZoneId ZONE = ZoneId.of("America/Argentina/Buenos_Aires");

    @Mock
    private BlockedTimeRangeRepository blockedTimeRangeRepository;

    @Mock
    private BlockedDayRepository blockedDayRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SlotHoldRepository slotHoldRepository;

    @Mock
    private CurrentUserResolver currentUserResolver;

    @InjectMocks
    private AppointmentService appointmentService;

    private User mockProvider;
    private LocalDate futureDate;

    @BeforeEach
    void setUp() {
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
        lenient().when(currentUserResolver.get()).thenReturn(mockProvider);

        futureDate = ZonedDateTime.now(ZONE).toLocalDate().plusDays(5);
    }

    @Test
    void createBlockedTimeRangeShouldSaveSuccessfully() {
        BlockTimeRangeCreateDTO dto = new BlockTimeRangeCreateDTO(futureDate, LocalTime.of(13, 0), LocalTime.of(14, 0), "Lunch", null);

        when(blockedDayRepository.existsByProviderAndDateAndEmployeeIsNull(mockProvider, futureDate)).thenReturn(false);
        when(blockedTimeRangeRepository.findByProviderAndDate(mockProvider, futureDate)).thenReturn(List.of());
        
        BlockedTimeRange mockSavedRange = new BlockedTimeRange(mockProvider, null, futureDate, LocalTime.of(13, 0), LocalTime.of(14, 0), "Lunch");
        mockSavedRange.setId(1L);
        when(blockedTimeRangeRepository.save(any(BlockedTimeRange.class))).thenReturn(mockSavedRange);

        BlockedTimeRangeDTO result = appointmentService.createBlockedTimeRange(dto);

        assertNotNull(result);
        assertEquals("Lunch", result.reason());
        assertEquals(LocalTime.of(13, 0), result.startTime());
        verify(blockedTimeRangeRepository).save(any(BlockedTimeRange.class));
    }

    @Test
    void createBlockedTimeRangeShouldFailIfEndTimeIsBeforeStartTime() {
        BlockTimeRangeCreateDTO dto = new BlockTimeRangeCreateDTO(futureDate, LocalTime.of(15, 0), LocalTime.of(14, 0), "Invalid", null);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> {
            appointmentService.createBlockedTimeRange(dto);
        });

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertTrue(exception.getReason().contains("End time must be after start time"));
    }

    @Test
    void createBlockedTimeRangeShouldFailIfDateIsInThePast() {
        LocalDate pastDate = ZonedDateTime.now(ZONE).toLocalDate().minusDays(1);
        BlockTimeRangeCreateDTO dto = new BlockTimeRangeCreateDTO(pastDate, LocalTime.of(10, 0), LocalTime.of(11, 0), "Past", null);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> {
            appointmentService.createBlockedTimeRange(dto);
        });

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertTrue(exception.getReason().contains("Cannot block past dates"));
    }

    @Test
    void createBlockedTimeRangeShouldFailIfOverlapsExistingRange() {
        BlockTimeRangeCreateDTO dto = new BlockTimeRangeCreateDTO(futureDate, LocalTime.of(13, 30), LocalTime.of(14, 30), "Meeting", null);

        BlockedTimeRange existingRange = new BlockedTimeRange(mockProvider, null, futureDate, LocalTime.of(13, 0), LocalTime.of(14, 0), "Lunch");

        when(blockedDayRepository.existsByProviderAndDateAndEmployeeIsNull(mockProvider, futureDate)).thenReturn(false);
        when(blockedTimeRangeRepository.findByProviderAndDate(mockProvider, futureDate)).thenReturn(List.of(existingRange));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> {
            appointmentService.createBlockedTimeRange(dto);
        });

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertTrue(exception.getReason().contains("solapa"));
    }

    @Test
    void deleteBlockedTimeRangeShouldDeleteSuccessfully() {
        BlockedTimeRange range = new BlockedTimeRange(mockProvider, null, futureDate, LocalTime.of(10, 0), LocalTime.of(11, 0), "Test");
        range.setId(10L);

        when(blockedTimeRangeRepository.findById(10L)).thenReturn(Optional.of(range));

        appointmentService.deleteBlockedTimeRange(10L);

        verify(blockedTimeRangeRepository).delete(range);
    }
}

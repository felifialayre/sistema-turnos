package ar.uba.fi.ingsoft1.product_example.appointment.blocking;

import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.ClientCancellationCounterService;
import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;

import ar.uba.fi.ingsoft1.product_example.telegram.notification.TelegramNotificationService;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BlockingServiceTimeRangeTest {

    private static final ZoneId ZONE = ZoneId.of("America/Argentina/Buenos_Aires");

    @Mock private BlockRepository blockRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private AppointmentRepository appointmentRepository;
    @Mock private ClientCancellationCounterService cancellationCounterService;
    @Mock private TelegramNotificationService telegramNotificationService;
    @Mock private CurrentUserResolver currentUserResolver;

    @InjectMocks
    private BlockingService blockingService;

    private User provider;
    private LocalDate futureDate;

    @BeforeEach
    void setUp() {
        provider = new User();
        provider.setId(1L);
        provider.setUsername("prestador@test.com");

        lenient().when(currentUserResolver.getCurrentUser()).thenReturn(provider);

        futureDate = ZonedDateTime.now(ZONE).toLocalDate().plusDays(5);
    }

    @Test
    void createTimeRangeBlockShouldSaveSuccessfully() {
        BlockCreateDTO dto = new BlockCreateDTO(futureDate, LocalTime.of(13, 0), LocalTime.of(14, 0), "Lunch", null);

        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(provider, futureDate))
                .thenReturn(false);
        when(blockRepository.findByProviderAndDate(provider, futureDate)).thenReturn(List.of());

        blockingService.createBlock(dto, false);

        verify(blockRepository).save(any(Block.class));
    }

    @Test
    void createTimeRangeBlockShouldFailIfEndTimeIsBeforeStartTime() {
        BlockCreateDTO dto = new BlockCreateDTO(futureDate, LocalTime.of(15, 0), LocalTime.of(14, 0), "Invalid", null);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> blockingService.createBlock(dto, false));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertTrue(exception.getReason().contains("End time must be after start time"));
    }

    @Test
    void createTimeRangeBlockShouldFailIfDateIsInThePast() {
        LocalDate pastDate = ZonedDateTime.now(ZONE).toLocalDate().minusDays(1);
        BlockCreateDTO dto = new BlockCreateDTO(pastDate, LocalTime.of(10, 0), LocalTime.of(11, 0), "Past", null);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> blockingService.createBlock(dto, false));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertTrue(exception.getReason().contains("Cannot block past dates"));
    }

    @Test
    void createTimeRangeBlockShouldFailIfFullDayBlockExists() {
        BlockCreateDTO dto = new BlockCreateDTO(futureDate, LocalTime.of(13, 0), LocalTime.of(14, 0), "Meeting", null);

        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(provider, futureDate))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> blockingService.createBlock(dto, false));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertTrue(exception.getReason().contains("día completo"));
    }

    @Test
    void createTimeRangeBlockShouldFailIfOverlapsExistingRange() {
        BlockCreateDTO dto = new BlockCreateDTO(futureDate, LocalTime.of(13, 30), LocalTime.of(14, 30), "Meeting", null);

        Block existingRange = new Block(provider, null, futureDate, LocalTime.of(13, 0), LocalTime.of(14, 0), "Lunch");

        when(blockRepository.existsByProviderAndDateAndStartTimeIsNullAndEmployeeIsNull(provider, futureDate))
                .thenReturn(false);
        when(blockRepository.findByProviderAndDate(provider, futureDate)).thenReturn(List.of(existingRange));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> blockingService.createBlock(dto, false));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertTrue(exception.getReason().contains("solapa"));
    }
}

package ar.uba.fi.ingsoft1.product_example.schedule;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.atLeastOnce;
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
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.repository.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;

@ExtendWith(MockitoExtension.class)
class ScheduleServiceTest {

    @Mock
    private ScheduleConfigRepository scheduleRepository;
    
    @Mock
    private UserRepository userRepository;
    
    @Mock
    private CatalogServiceRepository catalogServiceRepository;

    @InjectMocks
    private ScheduleService scheduleService;

    private User owner;
    private User otherUser;
    private CatalogService catalogService;

    private static final Long SERVICE_ID = 1L;

    @BeforeEach
    void setup() {
        owner = new User("owner@mail.com", "hash", UserRole.ADMIN);
        owner.setNombre("Owner");
        owner.setRubro("Peluquería");
        setId(owner, 1L);

        otherUser = new User("other@mail.com", "hash", UserRole.ADMIN);
        setId(otherUser, 2L);

        catalogService = new CatalogService("Corte", 30, new java.math.BigDecimal("1000.00"), owner);
        setCatalogServiceId(catalogService, SERVICE_ID);

        lenient().when(userRepository.findByUsername("owner@mail.com")).thenReturn(Optional.of(owner));
        lenient().when(userRepository.findByUsername("other@mail.com")).thenReturn(Optional.of(otherUser));
        lenient().when(catalogServiceRepository.findById(SERVICE_ID)).thenReturn(Optional.of(catalogService));

        mockSecurityContext("owner@mail.com");
    }

    private void mockSecurityContext(String username) {
        JwtUserDetails jwtUser = new JwtUserDetails(username, UserRole.ADMIN, "Peluquería", "Owner");
        Authentication authentication = mock(Authentication.class);
        lenient().when(authentication.getPrincipal()).thenReturn(jwtUser);
        SecurityContext securityContext = mock(SecurityContext.class);
        lenient().when(securityContext.getAuthentication()).thenReturn(authentication);
        SecurityContextHolder.setContext(securityContext);
    }

    private void setId(User user, Long id) {
        try {
            var field = User.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(user, id);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void setCatalogServiceId(CatalogService service, Long id) {
        try {
            var field = CatalogService.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(service, id);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private List<ScheduleConfig> buildDefaultConfigs() {
        List<ScheduleConfig> configs = new ArrayList<>();
        for (int i = 1; i <= 7; i++) {
            boolean isWeekend = (i == 6 || i == 7);
            ScheduleConfig sc = new ScheduleConfig(
                    (long) i, catalogService, i, !isWeekend,
                    LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0
            );
            configs.add(sc);
        }
        return configs;
    }

    @Test
    void getScheduleCreatesSevenDaysWhenNoneExist() {
        when(scheduleRepository.findByCatalogServiceOrderByDayOfWeekAsc(catalogService))
                .thenReturn(List.of());
        when(scheduleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        List<ScheduleConfigDTO> result = scheduleService.getSchedule(SERVICE_ID);

        assertEquals(7, result.size());
        verify(scheduleRepository, times(7)).save(any(ScheduleConfig.class));
    }

    @Test
    void getScheduleReturnsExistingConfigsWithoutCreating() {
        List<ScheduleConfig> existing = buildDefaultConfigs();
        when(scheduleRepository.findByCatalogServiceOrderByDayOfWeekAsc(catalogService))
                .thenReturn(existing);

        List<ScheduleConfigDTO> result = scheduleService.getSchedule(SERVICE_ID);

        assertEquals(7, result.size());
        verify(scheduleRepository, never()).save(any());
    }

    @Test
    void getScheduleDefaultsWeekdaysToActive() {
        when(scheduleRepository.findByCatalogServiceOrderByDayOfWeekAsc(catalogService))
                .thenReturn(List.of());
        when(scheduleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        List<ScheduleConfigDTO> result = scheduleService.getSchedule(SERVICE_ID);

        result.stream().filter(d -> d.dayOfWeek() <= 5).forEach(d ->
                assertTrue(d.active(), "Weekday " + d.dayOfWeek() + " should be active"));
        result.stream().filter(d -> d.dayOfWeek() > 5).forEach(d ->
                assertFalse(d.active(), "Weekend day " + d.dayOfWeek() + " should be inactive"));
    }

    @Test
    void getScheduleDefaultsToNineToEighteen() {
        when(scheduleRepository.findByCatalogServiceOrderByDayOfWeekAsc(catalogService))
                .thenReturn(List.of());
        when(scheduleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        List<ScheduleConfigDTO> result = scheduleService.getSchedule(SERVICE_ID);

        result.forEach(d -> {
            assertEquals(LocalTime.of(9, 0), d.startTime());
            assertEquals(LocalTime.of(18, 0), d.endTime());
        });
    }

    @Test
    void getScheduleThrowsNotFoundForNonExistentService() {
        when(catalogServiceRepository.findById(99L)).thenReturn(Optional.empty());

        var ex = assertThrows(ResponseStatusException.class,
                () -> scheduleService.getSchedule(99L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void getScheduleThrowsForbiddenForOtherUsersService() {
        mockSecurityContext("other@mail.com");

        var ex = assertThrows(ResponseStatusException.class,
                () -> scheduleService.getSchedule(SERVICE_ID));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void updateScheduleModifiesExistingConfigs() {
        List<ScheduleConfig> existing = buildDefaultConfigs();
        when(scheduleRepository.findByCatalogServiceOrderByDayOfWeekAsc(catalogService))
                .thenReturn(existing);
        when(scheduleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        List<ScheduleConfigDTO> updates = existing.stream().map(c -> {
            if (c.getDayOfWeek() == 1) {
                return new ScheduleConfigDTO(c.getId(), 1, false,
                        LocalTime.of(10, 0), LocalTime.of(16, 0), 60, 10);
            }
            return new ScheduleConfigDTO(c);
        }).toList();

        List<ScheduleConfigDTO> result = scheduleService.updateSchedule(SERVICE_ID, updates);

        assertNotNull(result);
        verify(scheduleRepository, atLeastOnce()).save(any(ScheduleConfig.class));
    }

    @Test
    void updateScheduleThrowsForbiddenForOtherUsersService() {
        mockSecurityContext("other@mail.com");

        var ex = assertThrows(ResponseStatusException.class,
                () -> scheduleService.updateSchedule(SERVICE_ID, List.of()));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void updateScheduleThrowsNotFoundForNonExistentService() {
        when(catalogServiceRepository.findById(99L)).thenReturn(Optional.empty());

        var ex = assertThrows(ResponseStatusException.class,
                () -> scheduleService.updateSchedule(99L, List.of()));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void updateSchedulePreservesSlotDurationAndPause() {
        List<ScheduleConfig> existing = buildDefaultConfigs();
        when(scheduleRepository.findByCatalogServiceOrderByDayOfWeekAsc(catalogService))
                .thenReturn(existing);
        when(scheduleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        List<ScheduleConfigDTO> updates = existing.stream().map(c ->
                new ScheduleConfigDTO(c.getId(), c.getDayOfWeek(), c.getActive(),
                        c.getStartTime(), c.getEndTime(), 45, 15)
        ).toList();

        scheduleService.updateSchedule(SERVICE_ID, updates);

        verify(scheduleRepository, atLeastOnce()).save(argThat(sc ->
                sc.getSlotDurationMinutes() == 45 && sc.getPauseMinutes() == 15
        ));
    }

    @Test
    void createDefaultScheduleCreatesSevenDaysForNewService() {
        when(scheduleRepository.findByCatalogServiceOrderByDayOfWeekAsc(catalogService))
                .thenReturn(List.of());
        when(scheduleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        scheduleService.createDefaultSchedule(catalogService);

        verify(scheduleRepository, times(7)).save(any(ScheduleConfig.class));
    }

    @Test
    void createDefaultScheduleDoesNothingWhenScheduleExists() {
        List<ScheduleConfig> existing = buildDefaultConfigs();
        when(scheduleRepository.findByCatalogServiceOrderByDayOfWeekAsc(catalogService))
                .thenReturn(existing);

        scheduleService.createDefaultSchedule(catalogService);

        verify(scheduleRepository, never()).save(any());
    }

    @Test
    void createDefaultScheduleSetsWeekdaysActiveAndWeekendsInactive() {
        when(scheduleRepository.findByCatalogServiceOrderByDayOfWeekAsc(catalogService))
                .thenReturn(List.of());
        when(scheduleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        scheduleService.createDefaultSchedule(catalogService);

        verify(scheduleRepository, times(5)).save(argThat(sc -> 
                sc.getDayOfWeek() <= 5 && sc.getActive()));
        verify(scheduleRepository, times(2)).save(argThat(sc -> 
                sc.getDayOfWeek() > 5 && !sc.getActive()));
    }

    @Test
    void createDefaultScheduleUsesServiceDurationMinutes() {
        when(scheduleRepository.findByCatalogServiceOrderByDayOfWeekAsc(catalogService))
                .thenReturn(List.of());
        when(scheduleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        scheduleService.createDefaultSchedule(catalogService);

        verify(scheduleRepository, times(7)).save(argThat(sc -> 
                sc.getSlotDurationMinutes() == catalogService.getDurationMinutes()));
    }

    @Test
    void updateScheduleThrowsBadRequestWhenEndTimeEqualsStartTime() {
        List<ScheduleConfig> existing = buildDefaultConfigs();
        lenient().when(scheduleRepository.findByCatalogServiceOrderByDayOfWeekAsc(catalogService))
                .thenReturn(existing);

        List<ScheduleConfigDTO> invalidUpdates = List.of(
                new ScheduleConfigDTO(1L, 1, true, LocalTime.of(10, 0), LocalTime.of(10, 0), 30, 0)
        );

        var ex = assertThrows(ResponseStatusException.class,
                () -> scheduleService.updateSchedule(SERVICE_ID, invalidUpdates));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("hora de fin"));
    }

    @Test
    void updateScheduleThrowsBadRequestWhenEndTimeBeforeStartTime() {
        List<ScheduleConfig> existing = buildDefaultConfigs();
        lenient().when(scheduleRepository.findByCatalogServiceOrderByDayOfWeekAsc(catalogService))
                .thenReturn(existing);

        List<ScheduleConfigDTO> invalidUpdates = List.of(
                new ScheduleConfigDTO(1L, 1, true, LocalTime.of(18, 0), LocalTime.of(9, 0), 30, 0)
        );

        var ex = assertThrows(ResponseStatusException.class,
                () -> scheduleService.updateSchedule(SERVICE_ID, invalidUpdates));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void updateScheduleAllowsInvalidTimeRangeWhenDayIsInactive() {
        List<ScheduleConfig> existing = buildDefaultConfigs();
        when(scheduleRepository.findByCatalogServiceOrderByDayOfWeekAsc(catalogService))
                .thenReturn(existing);
        when(scheduleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        List<ScheduleConfigDTO> updates = List.of(
                new ScheduleConfigDTO(1L, 1, false, LocalTime.of(18, 0), LocalTime.of(9, 0), 30, 0)
        );

        assertDoesNotThrow(() -> scheduleService.updateSchedule(SERVICE_ID, updates));
    }

    @Test
    void updateScheduleWithEmptyListDoesNotModifyAnything() {
        List<ScheduleConfig> existing = buildDefaultConfigs();
        when(scheduleRepository.findByCatalogServiceOrderByDayOfWeekAsc(catalogService))
                .thenReturn(existing);

        scheduleService.updateSchedule(SERVICE_ID, List.of());

        verify(scheduleRepository, never()).save(any());
    }

    @Test
    void updateScheduleIgnoresNonExistentDayOfWeek() {
        List<ScheduleConfig> existing = buildDefaultConfigs();
        when(scheduleRepository.findByCatalogServiceOrderByDayOfWeekAsc(catalogService))
                .thenReturn(existing);

        List<ScheduleConfigDTO> updates = List.of(
                new ScheduleConfigDTO(99L, 99, true, LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0)
        );

        assertDoesNotThrow(() -> scheduleService.updateSchedule(SERVICE_ID, updates));
        verify(scheduleRepository, never()).save(any());
    }

    @Test
    void updateScheduleModifiesOnlyMatchingDays() {
        List<ScheduleConfig> existing = buildDefaultConfigs();
        when(scheduleRepository.findByCatalogServiceOrderByDayOfWeekAsc(catalogService))
                .thenReturn(existing);
        when(scheduleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        List<ScheduleConfigDTO> updates = List.of(
                new ScheduleConfigDTO(1L, 1, false, LocalTime.of(10, 0), LocalTime.of(16, 0), 60, 10),
                new ScheduleConfigDTO(3L, 3, true, LocalTime.of(8, 0), LocalTime.of(20, 0), 45, 5)
        );

        scheduleService.updateSchedule(SERVICE_ID, updates);

        verify(scheduleRepository, times(2)).save(any(ScheduleConfig.class));
    }

    @Test
    void getScheduleReturnsConfigsInDayOfWeekOrder() {
        List<ScheduleConfig> existing = buildDefaultConfigs();
        when(scheduleRepository.findByCatalogServiceOrderByDayOfWeekAsc(catalogService))
                .thenReturn(existing);

        List<ScheduleConfigDTO> result = scheduleService.getSchedule(SERVICE_ID);

        for (int i = 0; i < result.size() - 1; i++) {
            assertTrue(result.get(i).dayOfWeek() < result.get(i + 1).dayOfWeek());
        }
    }

    @Test
    void getScheduleReturnsCorrectDTOFields() {
        List<ScheduleConfig> existing = buildDefaultConfigs();
        when(scheduleRepository.findByCatalogServiceOrderByDayOfWeekAsc(catalogService))
                .thenReturn(existing);

        List<ScheduleConfigDTO> result = scheduleService.getSchedule(SERVICE_ID);

        ScheduleConfigDTO monday = result.stream()
                .filter(d -> d.dayOfWeek() == 1)
                .findFirst()
                .orElseThrow();

        assertEquals(1L, monday.id());
        assertEquals(1, monday.dayOfWeek());
        assertTrue(monday.active());
        assertEquals(LocalTime.of(9, 0), monday.startTime());
        assertEquals(LocalTime.of(18, 0), monday.endTime());
        assertEquals(30, monday.slotDurationMinutes());
        assertEquals(0, monday.pauseMinutes());
    }

    @Test
    void getScheduleThrowsUnauthorizedWhenUserNotInRepository() {
        JwtUserDetails jwtUser = new JwtUserDetails("unknown@mail.com", UserRole.ADMIN, "Test", "Unknown");
        Authentication authentication = mock(Authentication.class);
        when(authentication.getPrincipal()).thenReturn(jwtUser);
        SecurityContext securityContext = mock(SecurityContext.class);
        when(securityContext.getAuthentication()).thenReturn(authentication);
        SecurityContextHolder.setContext(securityContext);
        when(userRepository.findByUsername("unknown@mail.com")).thenReturn(Optional.empty());

        var ex = assertThrows(ResponseStatusException.class,
                () -> scheduleService.getSchedule(SERVICE_ID));
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }
}
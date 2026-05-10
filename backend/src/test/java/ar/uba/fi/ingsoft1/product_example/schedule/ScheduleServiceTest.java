package ar.uba.fi.ingsoft1.product_example.schedule;

import ar.uba.fi.ingsoft1.product_example.catalog.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

class ScheduleServiceTest {

    private ScheduleService scheduleService;
    private ScheduleConfigRepository scheduleRepository;
    private UserRepository userRepository;
    private CatalogServiceRepository catalogServiceRepository;

    private User owner;
    private User otherUser;
    private CatalogService catalogService;

    private static final Long SERVICE_ID = 1L;

    @BeforeEach
    void setup() {
        scheduleRepository = mock(ScheduleConfigRepository.class);
        userRepository = mock(UserRepository.class);
        catalogServiceRepository = mock(CatalogServiceRepository.class);

        scheduleService = new ScheduleService(scheduleRepository, userRepository, catalogServiceRepository);

        owner = new User("owner@mail.com", "hash", UserRole.ADMIN);
        owner.setNombre("Owner");
        owner.setRubro("Peluquería");
        // Asignamos un ID al owner via reflection para poder comparar
        setId(owner, 1L);

        otherUser = new User("other@mail.com", "hash", UserRole.ADMIN);
        setId(otherUser, 2L);

        catalogService = new CatalogService("Corte", 30, new java.math.BigDecimal("1000.00"), owner);
        setCatalogServiceId(catalogService, SERVICE_ID);

        mockSecurityContext("owner@mail.com");
        when(userRepository.findByUsername("owner@mail.com")).thenReturn(Optional.of(owner));
        when(catalogServiceRepository.findById(SERVICE_ID)).thenReturn(Optional.of(catalogService));
    }

    // ────────────────────────────────────────────────────────────────────────
    // getSchedule
    // ────────────────────────────────────────────────────────────────────────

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

        // Days 1-5 (Mon-Fri) should be active, 6-7 (Sat-Sun) inactive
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
        when(userRepository.findByUsername("other@mail.com")).thenReturn(Optional.of(otherUser));

        var ex = assertThrows(ResponseStatusException.class,
                () -> scheduleService.getSchedule(SERVICE_ID));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    // ────────────────────────────────────────────────────────────────────────
    // updateSchedule
    // ────────────────────────────────────────────────────────────────────────

    @Test
    void updateScheduleModifiesExistingConfigs() {
        List<ScheduleConfig> existing = buildDefaultConfigs();
        when(scheduleRepository.findByCatalogServiceOrderByDayOfWeekAsc(catalogService))
                .thenReturn(existing);
        when(scheduleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // Desactivar el lunes (día 1) y cambiar horario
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
        when(userRepository.findByUsername("other@mail.com")).thenReturn(Optional.of(otherUser));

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

    // ────────────────────────────────────────────────────────────────────────
    // Helpers
    // ────────────────────────────────────────────────────────────────────────

    private void mockSecurityContext(String username) {
        var principal = new JwtUserDetails(username, UserRole.ADMIN, "Peluquería", "Owner");
        var auth = new UsernamePasswordAuthenticationToken(principal, null, List.of());
        SecurityContextHolder.getContext().setAuthentication(auth);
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

    @Test
    void updateScheduleWithBreakSuccessfully() {
        List<ScheduleConfig> existing = buildDefaultConfigs();
        when(scheduleRepository.findByCatalogServiceOrderByDayOfWeekAsc(catalogService))
                .thenReturn(existing);
        when(scheduleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // We simulate the activation of rest on Monday (day 1) from 1:00 p.m. to 2:00 p.m
        List<ScheduleConfigDTO> updates = existing.stream().map(c -> {
            if (c.getDayOfWeek() == 1) {
                return new ScheduleConfigDTO(c.getId(), 1, true,
                        LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0,
                        true, LocalTime.of(13, 0), LocalTime.of(14, 0));
            }
            return new ScheduleConfigDTO(c);
        }).toList();

        List<ScheduleConfigDTO> result = scheduleService.updateSchedule(SERVICE_ID, updates);

        assertNotNull(result);
        verify(scheduleRepository, atLeastOnce()).save(argThat(sc ->
                sc.getDayOfWeek() == 1 && Boolean.TRUE.equals(sc.getHasBreak()) &&
                sc.getBreakStartTime().equals(LocalTime.of(13, 0)) &&
                sc.getBreakEndTime().equals(LocalTime.of(14, 0))
        ));
    }

    @Test
    void updateScheduleDeactivatesBreakSuccessfully() {
        List<ScheduleConfig> existing = buildDefaultConfigs();
        // We simulate that there was already an active break
        existing.get(0).setHasBreak(true);
        existing.get(0).setBreakStartTime(LocalTime.of(13, 0));
        existing.get(0).setBreakEndTime(LocalTime.of(14, 0));

        when(scheduleRepository.findByCatalogServiceOrderByDayOfWeekAsc(catalogService))
                .thenReturn(existing);
        when(scheduleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // We deactivate the break on Monday (day 1)
        List<ScheduleConfigDTO> updates = existing.stream().map(c -> {
            if (c.getDayOfWeek() == 1) {
                return new ScheduleConfigDTO(c.getId(), 1, true,
                        LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0,
                        false, LocalTime.of(13, 0), LocalTime.of(14, 0));
            }
            return new ScheduleConfigDTO(c);
        }).toList();

        scheduleService.updateSchedule(SERVICE_ID, updates);

        verify(scheduleRepository, atLeastOnce()).save(argThat(sc ->
                sc.getDayOfWeek() == 1 && Boolean.FALSE.equals(sc.getHasBreak())
        ));
    }

    @Test
    void updateScheduleThrowsExceptionWhenBreakEndIsBeforeBreakStart() {
        List<ScheduleConfig> existing = buildDefaultConfigs();
        when(scheduleRepository.findByCatalogServiceOrderByDayOfWeekAsc(catalogService))
                .thenReturn(existing);

        // We try to set up a break where the end (1:00 p.m.) is before the start (2:00 p.m.)
        List<ScheduleConfigDTO> updates = List.of(
            new ScheduleConfigDTO(1L, 1, true,
                    LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0,
                    true, LocalTime.of(14, 0), LocalTime.of(13, 0))
        );

        var ex = assertThrows(ResponseStatusException.class,
                () -> scheduleService.updateSchedule(SERVICE_ID, updates));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertEquals("El fin del descanso debe ser posterior al inicio.", ex.getReason());
    }

    @Test
    void updateScheduleThrowsExceptionWhenBreakIsOutsideShift() {
        List<ScheduleConfig> existing = buildDefaultConfigs();
        when(scheduleRepository.findByCatalogServiceOrderByDayOfWeekAsc(catalogService))
                .thenReturn(existing);

        // Day from 9:00 a.m. to 6:00 p.m., we try to set the break from 8:00 a.m. to 8:30 a.m
        List<ScheduleConfigDTO> updates = List.of(
            new ScheduleConfigDTO(1L, 1, true,
                    LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0,
                    true, LocalTime.of(8, 0), LocalTime.of(8, 30))
        );

        var ex = assertThrows(ResponseStatusException.class,
                () -> scheduleService.updateSchedule(SERVICE_ID, updates));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertEquals("El descanso debe estar dentro del horario de la jornada.", ex.getReason());
    }
    
    @Test
    void updateScheduleThrowsExceptionWhenBreakEndsAfterShift() {
        List<ScheduleConfig> existing = buildDefaultConfigs();
        when(scheduleRepository.findByCatalogServiceOrderByDayOfWeekAsc(catalogService))
                .thenReturn(existing);

        // Day from 9:00 a.m. to 6:00 p.m., we try to set the break from 5:30 p.m. to 6:30 p.m.
        List<ScheduleConfigDTO> updates = List.of(
            new ScheduleConfigDTO(1L, 1, true,
                    LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0,
                    true, LocalTime.of(17, 30), LocalTime.of(18, 30))
        );

        var ex = assertThrows(ResponseStatusException.class,
                () -> scheduleService.updateSchedule(SERVICE_ID, updates));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertEquals("El descanso debe estar dentro del horario de la jornada.", ex.getReason());
    }
}
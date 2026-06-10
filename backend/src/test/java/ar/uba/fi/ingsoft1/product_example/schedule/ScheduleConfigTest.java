package ar.uba.fi.ingsoft1.product_example.schedule;

import java.math.BigDecimal;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;

class ScheduleConfigTest {

    private CatalogService catalogService;
    private User owner;

    @BeforeEach
    void setUp() {
        owner = new User("owner@test.com", "hash", UserRole.ADMIN);
        owner.setNombre("Owner");
        owner.setRubro("Peluqueria");
        catalogService = new CatalogService("Corte", 30, new BigDecimal("1000.00"), owner);
    }

    @Test
    void scheduleConfigStoresAllFields() {
        ScheduleConfig config = new ScheduleConfig(
                1L, catalogService, 1, true,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0
        );

        assertEquals(1L, config.getId());
        assertEquals(catalogService, config.getCatalogService());
        assertEquals(1, config.getDayOfWeek());
        assertTrue(config.getActive());
        assertEquals(LocalTime.of(9, 0), config.getStartTime());
        assertEquals(LocalTime.of(18, 0), config.getEndTime());
        assertEquals(30, config.getSlotDurationMinutes());
        assertEquals(0, config.getPauseMinutes());
    }

    @Test
    void scheduleConfigNoArgsConstructorCreatesEmptyObject() {
        ScheduleConfig config = new ScheduleConfig();

        assertNull(config.getId());
        assertNull(config.getCatalogService());
        assertNull(config.getDayOfWeek());
        assertNull(config.getActive());
        assertNull(config.getStartTime());
        assertNull(config.getEndTime());
        assertNull(config.getSlotDurationMinutes());
        assertNull(config.getPauseMinutes());
    }

    @Test
    void scheduleConfigSettersWorkCorrectly() {
        ScheduleConfig config = new ScheduleConfig();

        config.setId(5L);
        config.setCatalogService(catalogService);
        config.setDayOfWeek(3);
        config.setActive(false);
        config.setStartTime(LocalTime.of(10, 0));
        config.setEndTime(LocalTime.of(16, 0));
        config.setSlotDurationMinutes(45);
        config.setPauseMinutes(15);

        assertEquals(5L, config.getId());
        assertEquals(catalogService, config.getCatalogService());
        assertEquals(3, config.getDayOfWeek());
        assertFalse(config.getActive());
        assertEquals(LocalTime.of(10, 0), config.getStartTime());
        assertEquals(LocalTime.of(16, 0), config.getEndTime());
        assertEquals(45, config.getSlotDurationMinutes());
        assertEquals(15, config.getPauseMinutes());
    }

    @Test
    void scheduleConfigCanRepresentAllDaysOfWeek() {
        for (int day = 1; day <= 7; day++) {
            ScheduleConfig config = new ScheduleConfig(
                    (long) day, catalogService, day, true,
                    LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0
            );
            assertEquals(day, config.getDayOfWeek());
        }
    }

    @Test
    void scheduleConfigActiveCanBeTrue() {
        ScheduleConfig config = new ScheduleConfig(
                1L, catalogService, 1, true,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0
        );
        assertTrue(config.getActive());
    }

    @Test
    void scheduleConfigActiveCanBeFalse() {
        ScheduleConfig config = new ScheduleConfig(
                1L, catalogService, 6, false,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0
        );
        assertFalse(config.getActive());
    }

    @Test
    void scheduleConfigStartTimeCanBeEarlyMorning() {
        ScheduleConfig config = new ScheduleConfig(
                1L, catalogService, 1, true,
                LocalTime.of(6, 0), LocalTime.of(14, 0), 30, 0
        );
        assertEquals(LocalTime.of(6, 0), config.getStartTime());
    }

    @Test
    void scheduleConfigEndTimeCanBeLateNight() {
        ScheduleConfig config = new ScheduleConfig(
                1L, catalogService, 1, true,
                LocalTime.of(18, 0), LocalTime.of(23, 59), 30, 0
        );
        assertEquals(LocalTime.of(23, 59), config.getEndTime());
    }

    @Test
    void scheduleConfigSlotDurationCanVary() {
        ScheduleConfig config15 = new ScheduleConfig(
                1L, catalogService, 1, true,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 15, 0
        );
        ScheduleConfig config60 = new ScheduleConfig(
                2L, catalogService, 2, true,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 60, 0
        );
        ScheduleConfig config90 = new ScheduleConfig(
                3L, catalogService, 3, true,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 90, 0
        );

        assertEquals(15, config15.getSlotDurationMinutes());
        assertEquals(60, config60.getSlotDurationMinutes());
        assertEquals(90, config90.getSlotDurationMinutes());
    }

    @Test
    void scheduleConfigPauseMinutesCanVary() {
        ScheduleConfig configNoPause = new ScheduleConfig(
                1L, catalogService, 1, true,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0
        );
        ScheduleConfig configWithPause = new ScheduleConfig(
                2L, catalogService, 2, true,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 15
        );

        assertEquals(0, configNoPause.getPauseMinutes());
        assertEquals(15, configWithPause.getPauseMinutes());
    }

    @Test
    void scheduleConfigCatalogServiceRelationship() {
        ScheduleConfig config = new ScheduleConfig(
                1L, catalogService, 1, true,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0
        );

        assertNotNull(config.getCatalogService());
        assertEquals("Corte", config.getCatalogService().getName());
        assertEquals(owner, config.getCatalogService().getUser());
    }

    @Test
    void scheduleConfigCanUpdateActive() {
        ScheduleConfig config = new ScheduleConfig(
                1L, catalogService, 1, true,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0
        );
        assertTrue(config.getActive());

        config.setActive(false);
        assertFalse(config.getActive());

        config.setActive(true);
        assertTrue(config.getActive());
    }

    @Test
    void scheduleConfigCanUpdateTimes() {
        ScheduleConfig config = new ScheduleConfig(
                1L, catalogService, 1, true,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0
        );

        config.setStartTime(LocalTime.of(8, 0));
        config.setEndTime(LocalTime.of(20, 0));

        assertEquals(LocalTime.of(8, 0), config.getStartTime());
        assertEquals(LocalTime.of(20, 0), config.getEndTime());
    }

    @Test
    void scheduleConfigEqualsAndHashCode() {
        ScheduleConfig config1 = new ScheduleConfig(
                1L, catalogService, 1, true,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0
        );
        ScheduleConfig config2 = new ScheduleConfig(
                1L, catalogService, 1, true,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0
        );

        assertEquals(config1, config2);
        assertEquals(config1.hashCode(), config2.hashCode());
    }

    @Test
    void scheduleConfigNotEqualWithDifferentId() {
        ScheduleConfig config1 = new ScheduleConfig(
                1L, catalogService, 1, true,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0
        );
        ScheduleConfig config2 = new ScheduleConfig(
                2L, catalogService, 1, true,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0
        );

        assertNotEquals(config1, config2);
    }

    @Test
    void scheduleConfigToStringContainsRelevantInfo() {
        ScheduleConfig config = new ScheduleConfig(
                1L, catalogService, 1, true,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0
        );

        String toString = config.toString();
        assertTrue(toString.contains("dayOfWeek=1"));
        assertTrue(toString.contains("active=true"));
    }
}
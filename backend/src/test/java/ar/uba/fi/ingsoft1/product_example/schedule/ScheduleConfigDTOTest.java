package ar.uba.fi.ingsoft1.product_example.schedule;

import java.math.BigDecimal;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;

class ScheduleConfigDTOTest {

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
    void scheduleConfigDTOStoresAllFields() {
        ScheduleConfigDTO dto = new ScheduleConfigDTO(
                1L, 1, true,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0
        );

        assertEquals(1L, dto.id());
        assertEquals(1, dto.dayOfWeek());
        assertTrue(dto.active());
        assertEquals(LocalTime.of(9, 0), dto.startTime());
        assertEquals(LocalTime.of(18, 0), dto.endTime());
        assertEquals(30, dto.slotDurationMinutes());
        assertEquals(0, dto.pauseMinutes());
    }

    @Test
    void scheduleConfigDTOFromEntityMapsCorrectly() {
        ScheduleConfig config = new ScheduleConfig(
                5L, catalogService, 3, false,
                LocalTime.of(10, 0), LocalTime.of(16, 0), 45, 15
        );

        ScheduleConfigDTO dto = new ScheduleConfigDTO(config);

        assertEquals(5L, dto.id());
        assertEquals(3, dto.dayOfWeek());
        assertFalse(dto.active());
        assertEquals(LocalTime.of(10, 0), dto.startTime());
        assertEquals(LocalTime.of(16, 0), dto.endTime());
        assertEquals(45, dto.slotDurationMinutes());
        assertEquals(15, dto.pauseMinutes());
    }

    @Test
    void scheduleConfigDTOWithNullValues() {
        ScheduleConfigDTO dto = new ScheduleConfigDTO(
                null, null, null, null, null, null, null
        );

        assertNull(dto.id());
        assertNull(dto.dayOfWeek());
        assertNull(dto.active());
        assertNull(dto.startTime());
        assertNull(dto.endTime());
        assertNull(dto.slotDurationMinutes());
        assertNull(dto.pauseMinutes());
    }

    @Test
    void scheduleConfigDTOEquality() {
        ScheduleConfigDTO dto1 = new ScheduleConfigDTO(
                1L, 1, true,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0
        );
        ScheduleConfigDTO dto2 = new ScheduleConfigDTO(
                1L, 1, true,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0
        );

        assertEquals(dto1, dto2);
        assertEquals(dto1.hashCode(), dto2.hashCode());
    }

    @Test
    void scheduleConfigDTONotEqualWithDifferentValues() {
        ScheduleConfigDTO dto1 = new ScheduleConfigDTO(
                1L, 1, true,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0
        );
        ScheduleConfigDTO dto2 = new ScheduleConfigDTO(
                1L, 1, false,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0
        );

        assertNotEquals(dto1, dto2);
    }

    @Test
    void scheduleConfigDTOCanRepresentAllDaysOfWeek() {
        for (int day = 1; day <= 7; day++) {
            ScheduleConfigDTO dto = new ScheduleConfigDTO(
                    (long) day, day, true,
                    LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0
            );
            assertEquals(day, dto.dayOfWeek());
        }
    }

    @Test
    void scheduleConfigDTOActiveValues() {
        ScheduleConfigDTO activeDto = new ScheduleConfigDTO(
                1L, 1, true,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0
        );
        ScheduleConfigDTO inactiveDto = new ScheduleConfigDTO(
                2L, 2, false,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0
        );

        assertTrue(activeDto.active());
        assertFalse(inactiveDto.active());
    }

    @Test
    void scheduleConfigDTODifferentTimeRanges() {
        ScheduleConfigDTO earlyShift = new ScheduleConfigDTO(
                1L, 1, true,
                LocalTime.of(6, 0), LocalTime.of(14, 0), 30, 0
        );
        ScheduleConfigDTO lateShift = new ScheduleConfigDTO(
                2L, 1, true,
                LocalTime.of(14, 0), LocalTime.of(22, 0), 30, 0
        );

        assertEquals(LocalTime.of(6, 0), earlyShift.startTime());
        assertEquals(LocalTime.of(14, 0), earlyShift.endTime());
        assertEquals(LocalTime.of(14, 0), lateShift.startTime());
        assertEquals(LocalTime.of(22, 0), lateShift.endTime());
    }

    @Test
    void scheduleConfigDTODifferentSlotDurations() {
        ScheduleConfigDTO short15 = new ScheduleConfigDTO(
                1L, 1, true,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 15, 0
        );
        ScheduleConfigDTO medium30 = new ScheduleConfigDTO(
                2L, 1, true,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0
        );
        ScheduleConfigDTO long60 = new ScheduleConfigDTO(
                3L, 1, true,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 60, 0
        );

        assertEquals(15, short15.slotDurationMinutes());
        assertEquals(30, medium30.slotDurationMinutes());
        assertEquals(60, long60.slotDurationMinutes());
    }

    @Test
    void scheduleConfigDTODifferentPauseMinutes() {
        ScheduleConfigDTO noPause = new ScheduleConfigDTO(
                1L, 1, true,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0
        );
        ScheduleConfigDTO shortPause = new ScheduleConfigDTO(
                2L, 1, true,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 5
        );
        ScheduleConfigDTO longPause = new ScheduleConfigDTO(
                3L, 1, true,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 30
        );

        assertEquals(0, noPause.pauseMinutes());
        assertEquals(5, shortPause.pauseMinutes());
        assertEquals(30, longPause.pauseMinutes());
    }

    @Test
    void scheduleConfigDTOFromEntityPreservesAllData() {
        ScheduleConfig config = new ScheduleConfig(
                99L, catalogService, 7, false,
                LocalTime.of(8, 30), LocalTime.of(13, 45), 20, 10
        );

        ScheduleConfigDTO dto = new ScheduleConfigDTO(config);

        assertEquals(config.getId(), dto.id());
        assertEquals(config.getDayOfWeek(), dto.dayOfWeek());
        assertEquals(config.getActive(), dto.active());
        assertEquals(config.getStartTime(), dto.startTime());
        assertEquals(config.getEndTime(), dto.endTime());
        assertEquals(config.getSlotDurationMinutes(), dto.slotDurationMinutes());
        assertEquals(config.getPauseMinutes(), dto.pauseMinutes());
    }

    @Test
    void scheduleConfigDTOToStringContainsFields() {
        ScheduleConfigDTO dto = new ScheduleConfigDTO(
                1L, 1, true,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0
        );

        String toString = dto.toString();
        assertTrue(toString.contains("id=1"));
        assertTrue(toString.contains("dayOfWeek=1"));
        assertTrue(toString.contains("active=true"));
    }

    @Test
    void scheduleConfigDTOIdCanBeNull() {
        ScheduleConfigDTO dto = new ScheduleConfigDTO(
                null, 1, true,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0
        );

        assertNull(dto.id());
        assertEquals(1, dto.dayOfWeek());
    }

    @Test
    void scheduleConfigDTOFromMultipleEntities() {
        ScheduleConfig config1 = new ScheduleConfig(1L, catalogService, 1, true,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0);
        ScheduleConfig config2 = new ScheduleConfig(2L, catalogService, 2, true,
                LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0);

        ScheduleConfigDTO dto1 = new ScheduleConfigDTO(config1);
        ScheduleConfigDTO dto2 = new ScheduleConfigDTO(config2);

        assertNotEquals(dto1.id(), dto2.id());
        assertNotEquals(dto1.dayOfWeek(), dto2.dayOfWeek());
    }
}
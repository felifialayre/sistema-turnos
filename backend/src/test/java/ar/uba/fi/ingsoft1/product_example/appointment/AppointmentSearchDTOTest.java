package ar.uba.fi.ingsoft1.product_example.appointment;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

class AppointmentSearchDTOTest {

    @Test
    void normalizesPageNegativeToZero() {
        AppointmentSearchDTO dto = new AppointmentSearchDTO(Optional.empty(), -5, 10, Optional.empty());
        assertEquals(0, dto.page());
    }

    @Test
    void normalizesSizeBelowOneToOne() {
        AppointmentSearchDTO dto = new AppointmentSearchDTO(Optional.empty(), 0, 0, Optional.empty());
        assertEquals(1, dto.size());
    }

    @Test
    void normalizesSizeAboveHundredToHundred() {
        AppointmentSearchDTO dto = new AppointmentSearchDTO(Optional.empty(), 0, 500, Optional.empty());
        assertEquals(100, dto.size());
    }

    @Test
    void validSizeAndPagePassThrough() {
        AppointmentSearchDTO dto = new AppointmentSearchDTO(
                Optional.of("2026-06-01"), 2, 25, Optional.of("date,asc"));
        assertEquals(2, dto.page());
        assertEquals(25, dto.size());
        assertEquals("2026-06-01", dto.date().orElseThrow());
        assertEquals("date,asc", dto.sort().orElseThrow());
    }

    @Test
    void emptyOptionalsArePreserved() {
        AppointmentSearchDTO dto = new AppointmentSearchDTO(Optional.empty(), 0, 10, Optional.empty());
        org.junit.jupiter.api.Assertions.assertTrue(dto.date().isEmpty());
        org.junit.jupiter.api.Assertions.assertTrue(dto.sort().isEmpty());
    }
}

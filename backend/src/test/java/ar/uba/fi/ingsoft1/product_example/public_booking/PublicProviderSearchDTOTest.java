package ar.uba.fi.ingsoft1.product_example.public_booking;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class PublicProviderSearchDTOTest {

    @Test
    void normalizesPageNegativeToZero() {
        PublicProviderSearchDTO dto = new PublicProviderSearchDTO(Optional.empty(), -10, 20, Optional.empty());
        assertEquals(0, dto.page());
    }

    @Test
    void normalizesSizeBelowOneToOne() {
        PublicProviderSearchDTO dto = new PublicProviderSearchDTO(Optional.empty(), 0, 0, Optional.empty());
        assertEquals(1, dto.size());
    }

    @Test
    void normalizesSizeAboveHundredToHundred() {
        PublicProviderSearchDTO dto = new PublicProviderSearchDTO(Optional.empty(), 0, 999, Optional.empty());
        assertEquals(100, dto.size());
    }

    @Test
    void validValuesPassThrough() {
        PublicProviderSearchDTO dto = new PublicProviderSearchDTO(
                Optional.of(42L), 3, 50, Optional.of("name,asc"));
        assertEquals(42L, dto.serviceId().orElseThrow());
        assertEquals(3, dto.page());
        assertEquals(50, dto.size());
        assertEquals("name,asc", dto.sort().orElseThrow());
    }

    @Test
    void emptyOptionalsArePreserved() {
        PublicProviderSearchDTO dto = new PublicProviderSearchDTO(Optional.empty(), 0, 10, Optional.empty());
        assertTrue(dto.serviceId().isEmpty());
        assertTrue(dto.sort().isEmpty());
    }
}

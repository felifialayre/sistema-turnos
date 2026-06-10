package ar.uba.fi.ingsoft1.product_example.public_booking.dto;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

class PublicProviderSearchDTOTest {

    @Test
    void clampsNegativePageToZero() {
        PublicProviderSearchDTO dto = new PublicProviderSearchDTO(Optional.of(5L), -3, 10, Optional.empty());
        assertEquals(0, dto.page());
    }

    @Test
    void clampsSizeToAtLeastOne() {
        PublicProviderSearchDTO dto = new PublicProviderSearchDTO(Optional.empty(), 0, 0, Optional.empty());
        assertEquals(1, dto.size());
    }

    @Test
    void clampsSizeToMaximumOfHundred() {
        PublicProviderSearchDTO dto = new PublicProviderSearchDTO(Optional.empty(), 0, 500, Optional.empty());
        assertEquals(100, dto.size());
    }

    @Test
    void keepsValidValuesUntouched() {
        PublicProviderSearchDTO dto = new PublicProviderSearchDTO(Optional.of(7L), 2, 20, Optional.of("name"));
        assertEquals(2, dto.page());
        assertEquals(20, dto.size());
        assertEquals(Optional.of(7L), dto.serviceId());
        assertEquals(Optional.of("name"), dto.sort());
    }
}

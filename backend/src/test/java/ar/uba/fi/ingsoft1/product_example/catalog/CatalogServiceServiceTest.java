package ar.uba.fi.ingsoft1.product_example.catalog;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CatalogServiceServiceTest {

    private CatalogServiceRepository catalogServiceRepository;
    private CatalogServiceService catalogServiceService;

    private static final long ID = 1;
    private static final String NAME = "Corte";
    private static final Integer DURATION_MINUTES = 30;
    private static final BigDecimal PRICE = new BigDecimal("1200.50");

    @BeforeEach
    void setup() {
        catalogServiceRepository = mock();
        when(catalogServiceRepository.save(new CatalogService(NAME, DURATION_MINUTES, PRICE)))
                .thenReturn(new CatalogService(ID, NAME, DURATION_MINUTES, PRICE, true));
        catalogServiceService = new CatalogServiceService(catalogServiceRepository);
    }

    @Test
    void createWritesToDatabase() {
        var newService = new CatalogServiceCreateDTO(NAME, DURATION_MINUTES, PRICE);
        catalogServiceService.createService(newService);
        verify(catalogServiceRepository).save(new CatalogService(NAME, DURATION_MINUTES, PRICE));
    }

    @Test
    void createReturnsExactPriceAsText() {
        var newService = new CatalogServiceCreateDTO(NAME, DURATION_MINUTES, PRICE);
        var response = catalogServiceService.createService(newService);
        assertEquals(new CatalogServiceDTO(ID, NAME, DURATION_MINUTES, "1200.50", true), response);
    }

    @Test
    void deactivateKeepsServiceAndMarksItInactive() {
        var service = new CatalogService(ID, NAME, DURATION_MINUTES, PRICE, true);
        when(catalogServiceRepository.findById(ID)).thenReturn(Optional.of(service));
        when(catalogServiceRepository.save(new CatalogService(ID, NAME, DURATION_MINUTES, PRICE, false)))
                .thenReturn(new CatalogService(ID, NAME, DURATION_MINUTES, PRICE, false));

        var response = catalogServiceService.updateService(
                ID,
                new CatalogServiceUpdateDTO(null, null, null, false)
        );

        assertEquals(false, response.orElseThrow().active());
        verify(catalogServiceRepository).save(new CatalogService(ID, NAME, DURATION_MINUTES, PRICE, false));
    }
}

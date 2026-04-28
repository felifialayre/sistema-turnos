package ar.uba.fi.ingsoft1.product_example.catalog;

import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CatalogServiceServiceTest {

    private CatalogServiceRepository catalogServiceRepository;
    private UserRepository userRepository;
    private CatalogServiceService catalogServiceService;

    private static final long ID = 1;
    private static final String NAME = "Corte";
    private static final Integer DURATION_MINUTES = 30;
    private static final BigDecimal PRICE = new BigDecimal("1200.50");
    private static final String EMAIL = "admin@mail.com";

    private User adminUser;

    @BeforeEach
    void setup() {
        catalogServiceRepository = mock(CatalogServiceRepository.class);
        userRepository = mock(UserRepository.class);

        adminUser = new User(EMAIL, "password123", UserRole.ADMIN, "Admin", "Peluquería");

        Authentication authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn(EMAIL);
        SecurityContext securityContext = mock(SecurityContext.class);
        when(securityContext.getAuthentication()).thenReturn(authentication);
        SecurityContextHolder.setContext(securityContext);

        when(userRepository.findByUsername(EMAIL)).thenReturn(Optional.of(adminUser));
        when(catalogServiceRepository.existsByNameIgnoreCaseAndUser(NAME, adminUser)).thenReturn(false);
        when(catalogServiceRepository.save(new CatalogService(NAME, DURATION_MINUTES, PRICE, adminUser)))
                .thenReturn(new CatalogService(ID, adminUser, NAME, DURATION_MINUTES, PRICE, true));

        catalogServiceService = new CatalogServiceService(catalogServiceRepository, userRepository);
    }

    @Test
    void createWritesToDatabase() {
        var newService = new CatalogServiceCreateDTO(NAME, DURATION_MINUTES, PRICE);
        catalogServiceService.createService(newService);
        verify(catalogServiceRepository).save(new CatalogService(NAME, DURATION_MINUTES, PRICE, adminUser));
    }

    @Test
    void createReturnsExactPriceAsText() {
        var newService = new CatalogServiceCreateDTO(NAME, DURATION_MINUTES, PRICE);
        var response = catalogServiceService.createService(newService);
        assertEquals(new CatalogServiceDTO(ID, NAME, DURATION_MINUTES, "1200.50", true), response);
    }

    @Test
    void deactivateKeepsServiceAndMarksItInactive() {
        var service = new CatalogService(ID, adminUser, NAME, DURATION_MINUTES, PRICE, true);
        when(catalogServiceRepository.findByIdAndUser(ID, adminUser)).thenReturn(Optional.of(service));

        var savedService = new CatalogService(ID, adminUser, NAME, DURATION_MINUTES, PRICE, false);
        when(catalogServiceRepository.save(savedService)).thenReturn(savedService);

        var response = catalogServiceService.updateService(
                ID,
                new CatalogServiceUpdateDTO(null, null, null, false)
        );

        assertEquals(false, response.orElseThrow().active());
        verify(catalogServiceRepository).findByIdAndUser(ID, adminUser);
        verify(catalogServiceRepository).save(savedService);
    }
}

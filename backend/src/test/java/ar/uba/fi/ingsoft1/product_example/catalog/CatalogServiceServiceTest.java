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
    private static final String EMAIL = "test@prestador.com";

    private User testUser;

    @BeforeEach
    void setup() {
        catalogServiceRepository = mock(CatalogServiceRepository.class);
        userRepository = mock(UserRepository.class);

        // 1. Creamos un usuario de prueba (hardcodeado)
        testUser = new User(EMAIL, "password123", UserRole.PRESTADOR, "Juan", "Peluquería");

        // 2. Simulamos el Token de seguridad (hacemos de cuenta que Juan se logueó)
        Authentication authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn(EMAIL);
        SecurityContext securityContext = mock(SecurityContext.class);
        when(securityContext.getAuthentication()).thenReturn(authentication);
        SecurityContextHolder.setContext(securityContext);

        // 3. Simulamos que cuando el Service busque al usuario, el repo devuelva nuestro testUser
        when(userRepository.findByUsername(EMAIL)).thenReturn(Optional.of(testUser));

        // 4. Simulamos que NO existe un servicio con ese nombre para este usuario
        when(catalogServiceRepository.existsByNameIgnoreCaseAndUser(NAME, testUser)).thenReturn(false);

        // 5. Ajustamos el mock del save para que incluya al testUser en el constructor
        when(catalogServiceRepository.save(new CatalogService(NAME, DURATION_MINUTES, PRICE, testUser)))
                .thenReturn(new CatalogService(ID, testUser, NAME, DURATION_MINUTES, PRICE, true));

        // 6. Inyectamos ambos repositorios al crear el Service
        catalogServiceService = new CatalogServiceService(catalogServiceRepository, userRepository);
    }

    @Test
    void createWritesToDatabase() {
        var newService = new CatalogServiceCreateDTO(NAME, DURATION_MINUTES, PRICE);
        catalogServiceService.createService(newService);
        verify(catalogServiceRepository).save(new CatalogService(NAME, DURATION_MINUTES, PRICE, testUser));
    }

    @Test
    void createReturnsExactPriceAsText() {
        var newService = new CatalogServiceCreateDTO(NAME, DURATION_MINUTES, PRICE);
        var response = catalogServiceService.createService(newService);
        assertEquals(new CatalogServiceDTO(ID, NAME, DURATION_MINUTES, "1200.50", true), response);
    }

    @Test
    void deactivateKeepsServiceAndMarksItInactive() {
        // En Java, Lombok genera el constructor con todos los atributos en el orden que aparecen en la clase.
        // El orden es: id, user, name, durationMinutes, price, active
        var service = new CatalogService(ID, testUser, NAME, DURATION_MINUTES, PRICE, true);
        when(catalogServiceRepository.findById(ID)).thenReturn(Optional.of(service));

        var savedService = new CatalogService(ID, testUser, NAME, DURATION_MINUTES, PRICE, false);
        when(catalogServiceRepository.save(savedService)).thenReturn(savedService);

        var response = catalogServiceService.updateService(
                ID,
                new CatalogServiceUpdateDTO(null, null, null, false)
        );

        assertEquals(false, response.orElseThrow().active());
        verify(catalogServiceRepository).save(savedService);
    }
}
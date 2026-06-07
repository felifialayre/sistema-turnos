package ar.uba.fi.ingsoft1.product_example.catalog;

import ar.uba.fi.ingsoft1.product_example.catalog.dto.CatalogServiceSearchDTO;
import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.repository.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.catalog.service.CatalogQueryService;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CatalogQueryServiceTest {

    @Mock
    private CatalogServiceRepository catalogServiceRepository;

    @InjectMocks
    private CatalogQueryService queryService;

    private User adminUser;
    private User regularUser;
    private CatalogService activeService;
    private CatalogService inactiveService;

    @BeforeEach
    void setup() {
        adminUser = new User("admin@test.com", "hash", UserRole.ADMIN, "Juan", null, "Pelu");
        regularUser = new User("user@test.com", "hash", UserRole.USER, "Ana", null, "Cliente");
        
        activeService = new CatalogService(1L, adminUser, "Corte", 30, new BigDecimal("1200"), true);
        inactiveService = new CatalogService(2L, adminUser, "Tinte", 60, new BigDecimal("2500"), false);
    }
    
    @Test
    void adminGetServiceByIdReturnsOwnService() {
        when(catalogServiceRepository.findByIdAndUser(1L, adminUser)).thenReturn(Optional.of(activeService));
        var result = queryService.getServiceById(adminUser, 1L);
        assertTrue(result.isPresent());
        assertEquals("Corte", result.get().name());
    }

    @Test
    void adminGetServiceByIdReturnsEmptyWhenNotOwned() {
        when(catalogServiceRepository.findByIdAndUser(99L, adminUser)).thenReturn(Optional.empty());
        var result = queryService.getServiceById(adminUser, 99L);
        assertTrue(result.isEmpty());
    }

    @Test
    void userGetServiceByIdReturnsActiveService() {
        when(catalogServiceRepository.findByIdAndActive(1L, true)).thenReturn(Optional.of(activeService));
        var result = queryService.getServiceById(regularUser, 1L);
        assertTrue(result.isPresent());
    }

    @Test
    void userGetServiceByIdReturnsEmptyForInactiveService() {
        when(catalogServiceRepository.findByIdAndActive(2L, true)).thenReturn(Optional.empty());
        var result = queryService.getServiceById(regularUser, 2L);
        assertTrue(result.isEmpty());
    }

    @Test
    void adminGetServicesNoFilterReturnsOwnServices() {
        when(catalogServiceRepository.findByUser(adminUser)).thenReturn(List.of(activeService, inactiveService));
        var result = queryService.getServices(adminUser, new CatalogServiceSearchDTO(Optional.empty(), 0, 10, Optional.empty()));
        assertEquals(2, result.content().size());
        verify(catalogServiceRepository).findByUser(adminUser);
    }

    @Test
    void adminGetServicesFilteredByActiveTrue() {
        when(catalogServiceRepository.findByUserAndActive(adminUser, true)).thenReturn(List.of(activeService));
        var result = queryService.getServices(adminUser, new CatalogServiceSearchDTO(Optional.of(true), 0, 10, Optional.empty()));
        assertEquals(1, result.content().size());
        assertTrue(result.content().get(0).active());
        verify(catalogServiceRepository).findByUserAndActive(adminUser, true);
    }

    @Test
    void adminGetServicesFilteredByActiveFalse() {
        when(catalogServiceRepository.findByUserAndActive(adminUser, false)).thenReturn(List.of(inactiveService));
        var result = queryService.getServices(adminUser, new CatalogServiceSearchDTO(Optional.of(false), 0, 10, Optional.empty()));
        assertEquals(1, result.content().size());
        assertFalse(result.content().get(0).active());
    }

    @Test
    void adminGetServicesReturnsEmptyList() {
        when(catalogServiceRepository.findByUser(adminUser)).thenReturn(List.of());
        var result = queryService.getServices(adminUser, new CatalogServiceSearchDTO(Optional.empty(), 0, 10, Optional.empty()));
        assertTrue(result.content().isEmpty());
    }

    @Test
    void userGetServicesAlwaysReturnsOnlyActive() {
        when(catalogServiceRepository.findByActive(true)).thenReturn(List.of(activeService));
        var result = queryService.getServices(regularUser, new CatalogServiceSearchDTO(Optional.empty(), 0, 10, Optional.empty()));
        assertEquals(1, result.content().size());
        verify(catalogServiceRepository).findByActive(true);
    }
}
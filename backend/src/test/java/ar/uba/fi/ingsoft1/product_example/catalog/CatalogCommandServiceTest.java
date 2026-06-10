package ar.uba.fi.ingsoft1.product_example.catalog;

import ar.uba.fi.ingsoft1.product_example.catalog.dto.CatalogServiceCreateDTO;
import ar.uba.fi.ingsoft1.product_example.catalog.dto.CatalogServiceUpdateDTO;
import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.event.CatalogServiceCreatedEvent;
import ar.uba.fi.ingsoft1.product_example.catalog.event.CatalogServiceDeletedEvent;
import ar.uba.fi.ingsoft1.product_example.catalog.repository.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.catalog.service.CatalogCommandService;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CatalogCommandServiceTest {

    @Mock private CatalogServiceRepository catalogServiceRepository;
    @Mock private ApplicationEventPublisher eventPublisher;

    @InjectMocks private CatalogCommandService commandService;

    private User adminUser;
    private CatalogService existingService;

    @BeforeEach
    void setup() {
        adminUser = new User("admin@test.com", "hash", UserRole.ADMIN, "Juan", null, "Pelu");
        adminUser.setId(1L);
        existingService = new CatalogService(10L, adminUser, "Corte", 30, new BigDecimal("1200.50"), true);
    }

    @Test
    void createServicePublishesEventAndSaves() {
        var dto = new CatalogServiceCreateDTO("Corte", 30, new BigDecimal("1200.50"), null, null, null, null);
        when(catalogServiceRepository.existsByNameIgnoreCaseAndUser("Corte", adminUser)).thenReturn(false);
        when(catalogServiceRepository.save(any())).thenReturn(existingService);

        var result = commandService.createService(adminUser, dto);

        assertEquals("Corte", result.name());
        verify(catalogServiceRepository).save(any(CatalogService.class));
        verify(eventPublisher).publishEvent(any(CatalogServiceCreatedEvent.class));
    }

    @Test
    void createReturnsExactPriceAsText() {
        var dto = new CatalogServiceCreateDTO("Corte", 30, new BigDecimal("1200.50"), null, null, null, null);
        when(catalogServiceRepository.existsByNameIgnoreCaseAndUser("Corte", adminUser)).thenReturn(false);
        when(catalogServiceRepository.save(any())).thenReturn(existingService);

        var result = commandService.createService(adminUser, dto);
        assertEquals("1200.50", result.price());
    }

    @Test
    void createThrowsConflictWhenNameAlreadyExists() {
        when(catalogServiceRepository.existsByNameIgnoreCaseAndUser("Corte", adminUser)).thenReturn(true);
        var dto = new CatalogServiceCreateDTO("Corte", 30, new BigDecimal("1200"), null, null, null, null);

        var ex = assertThrows(ResponseStatusException.class, () -> commandService.createService(adminUser, dto));
        assertEquals(409, ex.getStatusCode().value());
    }

    @Test
    void createThrowsConflictForDuplicateNameCaseInsensitive() {
        when(catalogServiceRepository.existsByNameIgnoreCaseAndUser("corte", adminUser)).thenReturn(true);
        var dto = new CatalogServiceCreateDTO("corte", 30, new BigDecimal("1200"), null, null, null, null);

        var ex = assertThrows(ResponseStatusException.class, () -> commandService.createService(adminUser, dto));
        assertEquals(409, ex.getStatusCode().value());
    }

    @Test
    void createServiceWithDepositConfiguredSuccessfully() {
        var dto = new CatalogServiceCreateDTO("Balayage", 180, new BigDecimal("10000"), true, new BigDecimal("50"), false, null);
        var savedService = new CatalogService(11L, adminUser, "Balayage", 180, new BigDecimal("10000"), true);
        savedService.setDepositRequired(true);
        savedService.setDepositPercentage(new BigDecimal("50"));
        
        when(catalogServiceRepository.save(any())).thenReturn(savedService);

        var result = commandService.createService(adminUser, dto);

        assertTrue(result.depositRequired());
        assertEquals("50", result.depositPercentage());
    }

    @Test
    void createServiceWithoutDeposit_depositAmountIsNull() {
        var dto = new CatalogServiceCreateDTO("Corte", 30, new BigDecimal("1200.50"), null, null, null, null);
        when(catalogServiceRepository.save(any())).thenReturn(existingService);

        var result = commandService.createService(adminUser, dto);

        assertFalse(result.depositRequired());
        assertNull(result.depositAmount());
    }

    @Test
    void updateServiceNameOnly() {
        when(catalogServiceRepository.findByIdAndUser(10L, adminUser)).thenReturn(Optional.of(existingService));
        var updated = new CatalogService(10L, adminUser, "Corte premium", 30, new BigDecimal("1200.50"), true);
        when(catalogServiceRepository.save(any())).thenReturn(updated);

        var updateDTO = new CatalogServiceUpdateDTO("Corte premium", null, null, null, null, null, null, null);
        var response = commandService.updateService(adminUser, 10L, updateDTO);

        assertEquals("Corte premium", response.orElseThrow().name());
    }

    @Test
    void updateServicePriceOnly() {
        when(catalogServiceRepository.findByIdAndUser(10L, adminUser)).thenReturn(Optional.of(existingService));
        var updated = new CatalogService(10L, adminUser, "Corte", 30, new BigDecimal("1500.00"), true);
        when(catalogServiceRepository.save(any())).thenReturn(updated);

        var updateDTO = new CatalogServiceUpdateDTO(null, null, new BigDecimal("1500.00"), null, null, null, null, null);
        var response = commandService.updateService(adminUser, 10L, updateDTO);

        assertEquals("1500.00", response.orElseThrow().price());
    }

    @Test
    void updateServiceDurationMinutes() {
        when(catalogServiceRepository.findByIdAndUser(10L, adminUser)).thenReturn(Optional.of(existingService));
        var updated = new CatalogService(10L, adminUser, "Corte", 60, new BigDecimal("1200.50"), true);
        when(catalogServiceRepository.save(any())).thenReturn(updated);

        var updateDTO = new CatalogServiceUpdateDTO(null, 60, null, null, null, null, null, null);
        var response = commandService.updateService(adminUser, 10L, updateDTO);

        assertEquals(60, response.orElseThrow().durationMinutes());
    }

    @Test
    void deactivateKeepsServiceAndMarksItInactive() {
        when(catalogServiceRepository.findByIdAndUser(10L, adminUser)).thenReturn(Optional.of(existingService));
        var updated = new CatalogService(10L, adminUser, "Corte", 30, new BigDecimal("1200.50"), false);
        when(catalogServiceRepository.save(any())).thenReturn(updated);

        var updateDTO = new CatalogServiceUpdateDTO(null, null, null, false, null, null, null, null);
        var response = commandService.updateService(adminUser, 10L, updateDTO);

        assertFalse(response.orElseThrow().active());
    }

    @Test
    void reactivateInactiveService() {
        var inactiveService = new CatalogService(10L, adminUser, "Corte", 30, new BigDecimal("1200.50"), false);
        when(catalogServiceRepository.findByIdAndUser(10L, adminUser)).thenReturn(Optional.of(inactiveService));
        var updated = new CatalogService(10L, adminUser, "Corte", 30, new BigDecimal("1200.50"), true);
        when(catalogServiceRepository.save(any())).thenReturn(updated);

        var updateDTO = new CatalogServiceUpdateDTO(null, null, null, true, null, null, null, null);
        var response = commandService.updateService(adminUser, 10L, updateDTO);

        assertTrue(response.orElseThrow().active());
    }

    @Test
    void updateServiceReturnsEmptyWhenServiceNotOwnedByUser() {
        when(catalogServiceRepository.findByIdAndUser(10L, adminUser)).thenReturn(Optional.empty());

        var response = commandService.updateService(adminUser, 10L,
                new CatalogServiceUpdateDTO(null, null, null, false, null, null, null, null));

        assertTrue(response.isEmpty());
    }

    @Test
    void updateServiceToActivateDepositSuccessfully() {
        when(catalogServiceRepository.findByIdAndUser(10L, adminUser)).thenReturn(Optional.of(existingService));
        when(catalogServiceRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        var updateDTO = new CatalogServiceUpdateDTO(null, null, null, null, true, new BigDecimal("30"), true, null);
        var result = commandService.updateService(adminUser, 10L, updateDTO);

        assertTrue(result.get().depositRequired());
        assertEquals("30", result.get().depositPercentage());
        assertNotNull(result.get().depositAmount());
    }

    @Test
    void activateDepositWithoutPercentageThrowsError() {
        when(catalogServiceRepository.findByIdAndUser(10L, adminUser)).thenReturn(Optional.of(existingService));
        var updateDTO = new CatalogServiceUpdateDTO(null, null, null, null, true, null, false, null);

        var ex = assertThrows(ResponseStatusException.class, () -> commandService.updateService(adminUser, 10L, updateDTO));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void updateServiceDisablingDeposit_clearsDepositFields() {
        existingService.setDepositRequired(true);
        existingService.setDepositPercentage(new BigDecimal("50.00"));
        when(catalogServiceRepository.findByIdAndUser(10L, adminUser)).thenReturn(Optional.of(existingService));
        when(catalogServiceRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        var updateDTO = new CatalogServiceUpdateDTO(null, null, null, null, false, null, null, null);
        var response = commandService.updateService(adminUser, 10L, updateDTO);

        assertFalse(response.orElseThrow().depositRequired());
        assertNull(response.orElseThrow().depositAmount());
    }

    @Test
    void deleteServicePublishesEventAndDeletes() {
        when(catalogServiceRepository.findByIdAndUser(10L, adminUser)).thenReturn(Optional.of(existingService));

        commandService.deleteService(adminUser, 10L);

        verify(eventPublisher).publishEvent(any(CatalogServiceDeletedEvent.class));
        verify(catalogServiceRepository).delete(existingService);
        verify(catalogServiceRepository).flush();
    }

    @Test
    void deleteServiceWithActiveAppointmentsTriggersFkViolationReturns409() {
        when(catalogServiceRepository.findByIdAndUser(10L, adminUser)).thenReturn(Optional.of(existingService));
        doThrow(new DataIntegrityViolationException("fk violation")).when(catalogServiceRepository).delete(existingService);

        var ex = assertThrows(ResponseStatusException.class, () -> commandService.deleteService(adminUser, 10L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void deleteServiceThrowsNotFoundWhenNotOwned() {
        when(catalogServiceRepository.findByIdAndUser(10L, adminUser)).thenReturn(Optional.empty());

        var ex = assertThrows(ResponseStatusException.class, () -> commandService.deleteService(adminUser, 10L));
        assertEquals(404, ex.getStatusCode().value());
    }
}
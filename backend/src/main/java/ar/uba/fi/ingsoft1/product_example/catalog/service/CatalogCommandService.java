package ar.uba.fi.ingsoft1.product_example.catalog.service;

import ar.uba.fi.ingsoft1.product_example.catalog.dto.*;
import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.event.CatalogServiceCreatedEvent;
import ar.uba.fi.ingsoft1.product_example.catalog.event.CatalogServiceDeletedEvent;
import ar.uba.fi.ingsoft1.product_example.catalog.repository.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

@Service
@Transactional
@RequiredArgsConstructor
public class CatalogCommandService {

    private final CatalogServiceRepository catalogServiceRepository;
    private final ApplicationEventPublisher eventPublisher;

    public CatalogServiceDTO createService(User currentUser, CatalogServiceCreateDTO data) {
        if (catalogServiceRepository.existsByNameIgnoreCaseAndUser(data.name(), currentUser)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un servicio con ese nombre");
        }

        CatalogService newService = new CatalogService(data.name(), data.durationMinutes(), data.price(), currentUser);
        boolean depositRequired = Boolean.TRUE.equals(data.depositRequired());
        newService.setDepositRequired(depositRequired);
        
        if (depositRequired) {
            newService.setDepositPercentage(data.depositPercentage());
            newService.setDepositRefundable(data.depositRefundable());
        }
        if (data.cancellationWindowHours() != null) {
            newService.setCancellationWindowHours(data.cancellationWindowHours());
        }
        
        CatalogService savedService = catalogServiceRepository.save(newService);
        
        eventPublisher.publishEvent(new CatalogServiceCreatedEvent(savedService, currentUser));
        
        return new CatalogServiceDTO(savedService);
    }

    public Optional<CatalogServiceDTO> updateService(User currentUser, Long id, CatalogServiceUpdateDTO update) {
        return catalogServiceRepository.findByIdAndUser(id, currentUser)
                .map(service -> {
                    if (update.name() != null && !update.name().equalsIgnoreCase(service.getName())) {
                        if (catalogServiceRepository.existsByNameIgnoreCaseAndUser(update.name(), currentUser)) {
                            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un servicio con ese nombre");
                        }
                    }
                    if (Boolean.TRUE.equals(update.depositRequired()) && update.depositPercentage() == null && service.getDepositPercentage() == null) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El porcentaje de seña es obligatorio");
                    }
                    return update.applyTo(service);
                })
                .map(catalogServiceRepository::save)
                .map(CatalogServiceDTO::new);
    }

    public void deleteService(User currentUser, Long id) {
        CatalogService service = catalogServiceRepository.findByIdAndUser(id, currentUser)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        eventPublisher.publishEvent(new CatalogServiceDeletedEvent(service, currentUser));

        try {
            catalogServiceRepository.delete(service);
            catalogServiceRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, 
                "No se puede eliminar este servicio porque ya tiene turnos asociados. Te recomendamos desactivarlo.");
        }
    }
}
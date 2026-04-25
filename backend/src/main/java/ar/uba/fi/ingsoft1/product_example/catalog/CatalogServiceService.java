package ar.uba.fi.ingsoft1.product_example.catalog;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
@RequiredArgsConstructor
class CatalogServiceService {

    private final CatalogServiceRepository catalogServiceRepository;

    public List<CatalogServiceDTO> getServices(CatalogServiceSearchDTO filter) {
        return filter.active()
                .map(catalogServiceRepository::findByActive)
                .orElseGet(catalogServiceRepository::findAll)
                .stream()
                .map(CatalogServiceDTO::new)
                .toList();
    }

    public Optional<CatalogServiceDTO> getServiceById(long id) {
        return catalogServiceRepository.findById(id).map(CatalogServiceDTO::new);
    }

    public CatalogServiceDTO createService(CatalogServiceCreateDTO data) {
        return new CatalogServiceDTO(catalogServiceRepository.save(data.asCatalogService()));
    }

    public Optional<CatalogServiceDTO> updateService(Long id, CatalogServiceUpdateDTO update) {
        return catalogServiceRepository.findById(id)
                .map(update::applyTo)
                .map(catalogServiceRepository::save)
                .map(CatalogServiceDTO::new);
    }
}

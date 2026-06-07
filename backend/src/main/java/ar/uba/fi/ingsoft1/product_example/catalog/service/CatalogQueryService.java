package ar.uba.fi.ingsoft1.product_example.catalog.service;

import ar.uba.fi.ingsoft1.product_example.catalog.dto.CatalogServiceDTO;
import ar.uba.fi.ingsoft1.product_example.catalog.dto.CatalogServiceSearchDTO;
import ar.uba.fi.ingsoft1.product_example.catalog.repository.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.shared.PageResponse;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class CatalogQueryService {

    private final CatalogServiceRepository catalogServiceRepository;

    public PageResponse<CatalogServiceDTO> getServices(User currentUser, CatalogServiceSearchDTO filter) {
        List<CatalogServiceDTO> allItems;

        if (currentUser.getRole() == UserRole.ADMIN) {
            allItems = filter.active()
                    .map(active -> catalogServiceRepository.findByUserAndActive(currentUser, active))
                    .orElseGet(() -> catalogServiceRepository.findByUser(currentUser))
                    .stream().map(CatalogServiceDTO::new).toList();
        } else {
            allItems = filter.active()
                    .map(catalogServiceRepository::findByActive)
                    .orElseGet(() -> catalogServiceRepository.findByActive(true))
                    .stream().map(CatalogServiceDTO::new).toList();
        }

        long totalElements = allItems.size();
        int startIdx = filter.page() * filter.size();
        int endIdx = Math.min(startIdx + filter.size(), allItems.size());
        
        return PageResponse.of(allItems.subList(startIdx, endIdx), filter.page(), filter.size(), totalElements);
    }

    public Optional<CatalogServiceDTO> getServiceById(User currentUser, long id) {
        if (currentUser.getRole() == UserRole.ADMIN) {
            return catalogServiceRepository.findByIdAndUser(id, currentUser).map(CatalogServiceDTO::new);
        }
        return catalogServiceRepository.findByIdAndActive(id, true).map(CatalogServiceDTO::new);
    }
}
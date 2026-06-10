package ar.uba.fi.ingsoft1.product_example.catalog.repository;

import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CatalogServiceRepository extends JpaRepository<CatalogService, Long> {
    List<CatalogService> findByActive(Boolean active);
    List<CatalogService> findByUser(User user);
    List<CatalogService> findByUserAndActive(User user, Boolean active);
    Optional<CatalogService> findByIdAndUser(Long id, User user);
    Optional<CatalogService> findByIdAndActive(Long id, Boolean active);
    boolean existsByNameIgnoreCaseAndUser(String name, User user);
}
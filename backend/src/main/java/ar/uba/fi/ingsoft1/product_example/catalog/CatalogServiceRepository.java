package ar.uba.fi.ingsoft1.product_example.catalog;

import org.springframework.data.jpa.repository.JpaRepository;
import ar.uba.fi.ingsoft1.product_example.user.User;

import java.util.List;

interface CatalogServiceRepository extends JpaRepository<CatalogService, Long> {
    List<CatalogService> findByActive(Boolean active);

    boolean existsByNameIgnoreCaseAndUser(String name, User user);
}

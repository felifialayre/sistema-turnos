package ar.uba.fi.ingsoft1.product_example.catalog;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

interface CatalogServiceRepository extends JpaRepository<CatalogService, Long> {
    List<CatalogService> findByActive(Boolean active);
}

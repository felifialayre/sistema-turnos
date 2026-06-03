package ar.uba.fi.ingsoft1.product_example.catalog;

import ar.uba.fi.ingsoft1.product_example.shared.PageResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.DeleteMapping;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/catalog-services")
@Validated
@RequiredArgsConstructor
@Tag(name = "Catalog services")
class CatalogServiceRestController {

    private final CatalogServiceService catalogServiceService;

    @GetMapping
    public PageResponse<CatalogServiceDTO> getServices(
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sort
    ) {
        CatalogServiceSearchDTO filter = new CatalogServiceSearchDTO(
                Optional.ofNullable(active),
                page,
                size,
                Optional.ofNullable(sort)
        );
        return catalogServiceService.getServices(filter);
    }

    @GetMapping("/{id}")
    public ResponseEntity<CatalogServiceDTO> getServiceById(@PathVariable long id) {
        return catalogServiceService.getServiceById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CatalogServiceDTO createService(@Valid @RequestBody CatalogServiceCreateDTO data) {
        return catalogServiceService.createService(data);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<CatalogServiceDTO> updateService(
            @PathVariable Long id,
            @Valid @RequestBody CatalogServiceUpdateDTO data
    ) {
        return catalogServiceService.updateService(id, data)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteService(@PathVariable Long id) {
        catalogServiceService.deleteService(id);
    }
}

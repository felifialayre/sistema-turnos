package ar.uba.fi.ingsoft1.product_example.catalog.controller;

import ar.uba.fi.ingsoft1.product_example.catalog.dto.*;
import ar.uba.fi.ingsoft1.product_example.catalog.service.CatalogCommandService;
import ar.uba.fi.ingsoft1.product_example.catalog.service.CatalogQueryService;
import ar.uba.fi.ingsoft1.product_example.employee.util.SecurityContextHelper;
import ar.uba.fi.ingsoft1.product_example.shared.PageResponse;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/catalog-services")
@Validated
@RequiredArgsConstructor
@Tag(name = "Catalog services")
public class CatalogServiceRestController {

    private final CatalogQueryService queryService;
    private final CatalogCommandService commandService;
    private final SecurityContextHelper securityContextHelper;

    @GetMapping
    public PageResponse<CatalogServiceDTO> getServices(
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sort) {
        User currentUser = securityContextHelper.getCurrentUser();
        return queryService.getServices(currentUser, new CatalogServiceSearchDTO(Optional.ofNullable(active), page, size, Optional.ofNullable(sort)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CatalogServiceDTO> getServiceById(@PathVariable long id) {
        return queryService.getServiceById(securityContextHelper.getCurrentUser(), id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CatalogServiceDTO createService(@Valid @RequestBody CatalogServiceCreateDTO data) {
        return commandService.createService(securityContextHelper.getCurrentUser(), data);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<CatalogServiceDTO> updateService(
            @PathVariable Long id, @Valid @RequestBody CatalogServiceUpdateDTO data) {
        return commandService.updateService(securityContextHelper.getCurrentUser(), id, data)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteService(@PathVariable Long id) {
        commandService.deleteService(securityContextHelper.getCurrentUser(), id);
    }
}
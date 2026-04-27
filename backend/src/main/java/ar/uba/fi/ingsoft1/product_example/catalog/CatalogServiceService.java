package ar.uba.fi.ingsoft1.product_example.catalog;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
@RequiredArgsConstructor
class CatalogServiceService {

    private final CatalogServiceRepository catalogServiceRepository;
    private final UserRepository userRepository;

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
        // 1. Obtenemos el email del usuario desde el Token de seguridad
        String email = SecurityContextHolder.getContext().getAuthentication().getName();

        // 2. Buscamos al usuario en la BD usando el UserRepository
        User currentUser = userRepository.findByUsername(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));

        // 3. Regla de negocio: nombre único por perfil
        if (catalogServiceRepository.existsByNameIgnoreCaseAndUser(data.name(), currentUser)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya tienes un servicio con ese nombre");
        }

        // 4. Creamos y guardamos
        CatalogService newService = new CatalogService(
                data.name(),
                data.durationMinutes(),
                data.price(),
                currentUser
        );
        return new CatalogServiceDTO(catalogServiceRepository.save(newService));
    }

    public Optional<CatalogServiceDTO> updateService(Long id, CatalogServiceUpdateDTO update) {
        return catalogServiceRepository.findById(id)
                .map(update::applyTo)
                .map(catalogServiceRepository::save)
                .map(CatalogServiceDTO::new);
    }
}

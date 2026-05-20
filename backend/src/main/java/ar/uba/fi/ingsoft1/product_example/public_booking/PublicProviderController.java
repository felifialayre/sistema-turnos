package ar.uba.fi.ingsoft1.product_example.public_booking;

import ar.uba.fi.ingsoft1.product_example.catalog.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.catalog.CatalogServiceDTO;
import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.UserRole;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.List;

@RestController
@RequestMapping("/public/providers")
@RequiredArgsConstructor
@Tag(name = "Public provider")
class PublicProviderController {

    private final UserRepository userRepository;
    private final CatalogServiceRepository catalogServiceRepository;

    @GetMapping("/{slug}")
    PublicProviderDTO getProvider(@PathVariable String slug) {
        User provider = userRepository.findAll().stream()
                .filter(user -> user.getRole() == UserRole.ADMIN)
                .filter(user -> matchesSlug(user, slug))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Prestador no encontrado."));

        List<CatalogServiceDTO> services = catalogServiceRepository.findByUserAndActive(provider, true)
                .stream()
                .map(CatalogServiceDTO::new)
                .toList();

        return new PublicProviderDTO(
                provider.getNombre() != null && !provider.getNombre().isBlank() ? provider.getNombre() : provider.getUsername(),
                provider.getRubro() != null ? provider.getRubro() : "Sin definir",
                provider.getPublicBookingUrl(),
                services.size(),
                services
        );
    }

    private boolean matchesSlug(User user, String slug) {
        String username = user.getUsername();
        String expectedSlug = username.contains("@") ? username.substring(0, username.indexOf("@")) : username;
        return expectedSlug.equalsIgnoreCase(slug);
    }
}

package ar.uba.fi.ingsoft1.product_example.schedule.security;

import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
@RequiredArgsConstructor
public class ScheduleSecurityValidator {

    private final CurrentUserResolver currentUserResolver;

    public void validateServiceOwnership(CatalogService service) {
        User user = currentUserResolver.getCurrentUser();
        if (!service.getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes permisos para modificar este horario.");
        }
    }
}
package ar.uba.fi.ingsoft1.product_example.schedule.security;

import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.shared.exception.ForbiddenException;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ScheduleSecurityValidator {

    private final CurrentUserResolver currentUserResolver;

    public void validateServiceOwnership(CatalogService service) {
        User user = currentUserResolver.getCurrentUser();
        if (!service.getUser().getId().equals(user.getId())) {
            throw new ForbiddenException("No tienes permisos para modificar este horario.");
        }
    }
}
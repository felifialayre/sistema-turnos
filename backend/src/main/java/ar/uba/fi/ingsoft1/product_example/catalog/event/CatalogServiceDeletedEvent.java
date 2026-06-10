package ar.uba.fi.ingsoft1.product_example.catalog.event;

import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import org.springframework.context.ApplicationEvent;

public class CatalogServiceDeletedEvent extends ApplicationEvent {
    private final User currentUser;

    public CatalogServiceDeletedEvent(CatalogService catalogService, User currentUser) {
        super(catalogService);
        this.currentUser = currentUser;
    }

    public CatalogService getCatalogService() {
        return (CatalogService) getSource();
    }

    public User getCurrentUser() {
        return currentUser;
    }
}
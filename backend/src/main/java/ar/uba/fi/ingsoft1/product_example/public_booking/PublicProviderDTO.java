package ar.uba.fi.ingsoft1.product_example.public_booking;

import ar.uba.fi.ingsoft1.product_example.catalog.CatalogServiceDTO;

import java.util.List;

record PublicProviderDTO(
        String name,
        String rubro,
        String publicBookingUrl,
        int activeServicesCount,
        List<CatalogServiceDTO> services,
        String horarioApertura,
        String horarioCierre,
        List<Integer> diasAtencion
) {
}

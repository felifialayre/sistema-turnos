package ar.uba.fi.ingsoft1.product_example.public_booking;

import ar.uba.fi.ingsoft1.product_example.catalog.dto.CatalogServiceDTO;

import java.util.List;
import java.util.Map;

record PublicProviderDTO(
        String name,
        String rubro,
        String publicBookingUrl,
        int activeServicesCount,
        List<CatalogServiceDTO> services,
        String horarioApertura,
        String horarioCierre,
        List<Integer> diasAtencion,
        Map<Integer, DayScheduleDTO> horariosPorDia,
        String transferAlias,
        boolean bookingReady
) {
    record DayScheduleDTO(String apertura, String cierre) {}
}

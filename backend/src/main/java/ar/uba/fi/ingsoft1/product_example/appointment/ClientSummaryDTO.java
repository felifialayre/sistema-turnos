package ar.uba.fi.ingsoft1.product_example.appointment;

/**
 * Resumen de un cliente del prestador, derivado de sus turnos.
 * Serializa al shape que espera el front (services/types.ts -> Client).
 */
public record ClientSummaryDTO(
    String id,
    String name,
    String email,
    String phone,
    int visits,
    String lastVisit
) {
}

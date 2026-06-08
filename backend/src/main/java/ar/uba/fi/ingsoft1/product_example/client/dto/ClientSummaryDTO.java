package ar.uba.fi.ingsoft1.product_example.client.dto;

public record ClientSummaryDTO(
    String id,
    String name,
    String email,
    String phone,
    int visits,
    String lastVisit
) {
}

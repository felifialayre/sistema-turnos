package ar.uba.fi.ingsoft1.product_example.catalog;

record CatalogServiceDTO(
        long id,
        String name,
        Integer durationMinutes,
        String price,
        Boolean active
) {
    public CatalogServiceDTO(CatalogService service) {
        this(
                service.getId(),
                service.getName(),
                service.getDurationMinutes(),
                service.getPrice().toPlainString(),
                service.getActive()
        );
    }
}

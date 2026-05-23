package ar.uba.fi.ingsoft1.product_example.user;

public record ProviderProfileDTO(
    String nombre,
    String username,
    String rubro,
    String nombreLocal,
    String horarioApertura,
    String horarioCierre
) {
    public static ProviderProfileDTO from(User user) {
        return new ProviderProfileDTO(
            user.getNombre(),
            user.getUsername(),
            user.getRubro(),
            user.getNombreLocal(),
            user.getHorarioApertura(),
            user.getHorarioCierre()
        );
    }
}
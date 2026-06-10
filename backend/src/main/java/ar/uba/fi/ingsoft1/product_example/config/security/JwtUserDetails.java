package ar.uba.fi.ingsoft1.product_example.config.security;

import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;

public record JwtUserDetails (
        String username,
        UserRole role,
        String category,
        String name,
        String telegramBotLink,
        String publicBookingUrl
) {
    public JwtUserDetails(String username, UserRole role, String category, String name) {
        this(username, role, category, name, null, null);
    }
}
package ar.uba.fi.ingsoft1.product_example.public_booking.util;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class PublicBookingSecurityHelper {

    public String getAuthenticatedUserEmailIfClient() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof JwtUserDetails jwt)) {
            return null;
        }
        if (jwt.role() != UserRole.USER) {
            return null;
        }
        String email = jwt.username();
        if (email == null || email.isBlank()) {
            return null;
        }
        return email;
    }
}
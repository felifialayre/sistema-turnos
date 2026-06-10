package ar.uba.fi.ingsoft1.product_example.public_booking.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;

class PublicBookingSecurityHelperTest {

    private final PublicBookingSecurityHelper helper = new PublicBookingSecurityHelper();

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    private void setPrincipal(Object principal) {
        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(principal);
        SecurityContext ctx = mock(SecurityContext.class);
        when(ctx.getAuthentication()).thenReturn(auth);
        SecurityContextHolder.setContext(ctx);
    }

    @Test
    void returnsNullWhenNoAuthentication() {
        SecurityContext ctx = mock(SecurityContext.class);
        when(ctx.getAuthentication()).thenReturn(null);
        SecurityContextHolder.setContext(ctx);

        assertNull(helper.getAuthenticatedUserEmailIfClient());
    }

    @Test
    void returnsNullWhenPrincipalIsNotJwtUserDetails() {
        setPrincipal("anonymousUser");
        assertNull(helper.getAuthenticatedUserEmailIfClient());
    }

    @Test
    void returnsNullWhenRoleIsNotUser() {
        setPrincipal(new JwtUserDetails("admin@test.com", UserRole.ADMIN, "x", "Admin"));
        assertNull(helper.getAuthenticatedUserEmailIfClient());
    }

    @Test
    void returnsNullWhenClientEmailIsBlank() {
        setPrincipal(new JwtUserDetails("", UserRole.USER, "x", "Cliente"));
        assertNull(helper.getAuthenticatedUserEmailIfClient());
    }

    @Test
    void returnsEmailForLoggedInClient() {
        setPrincipal(new JwtUserDetails("cliente@test.com", UserRole.USER, "x", "Cliente"));
        assertEquals("cliente@test.com", helper.getAuthenticatedUserEmailIfClient());
    }
}

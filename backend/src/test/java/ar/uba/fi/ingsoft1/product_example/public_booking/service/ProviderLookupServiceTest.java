package ar.uba.fi.ingsoft1.product_example.public_booking.service;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;
import ar.uba.fi.ingsoft1.product_example.user.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class ProviderLookupServiceTest {

    @Mock private UserRepository userRepository;

    @InjectMocks private ProviderLookupService providerLookupService;

    @Test
    void findBySlug_returnsFirstMatch() {
        User u = new User();
        u.setId(1L);
        when(userRepository.findBySlug(UserRole.ADMIN, "juan")).thenReturn(List.of(u));

        assertSame(u, providerLookupService.findBySlug("juan"));
    }

    @Test
    void findBySlug_noMatch_throws404() {
        when(userRepository.findBySlug(UserRole.ADMIN, "fantasma")).thenReturn(List.of());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> providerLookupService.findBySlug("fantasma"));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }
}

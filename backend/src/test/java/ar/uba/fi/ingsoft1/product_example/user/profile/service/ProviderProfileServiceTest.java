package ar.uba.fi.ingsoft1.product_example.user.profile.service;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;
import ar.uba.fi.ingsoft1.product_example.user.repository.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.profile.dto.ProviderProfileDTO;
import ar.uba.fi.ingsoft1.product_example.user.profile.dto.ProviderProfileUpdateDTO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProviderProfileServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private SecurityContext securityContext;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private ProviderProfileService providerProfileService;

    private User mockUser;
    private JwtUserDetails jwtUserDetails;

    @BeforeEach
    void setUp() {
        mockUser = new User("prestador@test.com", "password", UserRole.ADMIN, "Juan", "Perez", "Peluquería");
        mockUser.setNombreLocal("Local de Juan");
        mockUser.setHorarioApertura("09:00");
        mockUser.setHorarioCierre("18:00");
        mockUser.setDiasAtencion("1,2,3,4,5");

        jwtUserDetails = new JwtUserDetails("prestador@test.com", UserRole.ADMIN, "Peluquería", "Juan Perez");

        SecurityContextHolder.setContext(securityContext);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void mockAuthentication() {
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn(jwtUserDetails);
        when(userRepository.findByUsername("prestador@test.com")).thenReturn(Optional.of(mockUser));
    }

    @Test
    void getProfile_ReturnsCorrectDataForAuthenticatedUser() {
        mockAuthentication();

        ProviderProfileDTO profile = providerProfileService.getProfile();

        assertNotNull(profile);
        assertEquals("prestador@test.com", profile.username());
        assertEquals("Local de Juan", profile.nombreLocal());
        assertEquals(List.of(1, 2, 3, 4, 5), profile.diasAtencion());
    }

    @Test
    void getProfile_ThrowsUnauthorizedIfNoPrincipal() {
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn("anonymousUser"); // No es instancia de JwtUserDetails

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, 
                () -> providerProfileService.getProfile());
        
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }

    @Test
    void updateProfile_ModifiesUserAndSavesToDatabase() {
        mockAuthentication();
        when(userRepository.save(any(User.class))).thenReturn(mockUser);

        ProviderProfileUpdateDTO updateDTO = new ProviderProfileUpdateDTO(
                "Nuevo Local", 
                "10:00", 
                "20:00", 
                List.of(1, 2, 3), 
                Map.of(1, new ProviderProfileUpdateDTO.DayScheduleInput("10:00", "20:00")),
                "alias.juan"
        );

        ProviderProfileDTO result = providerProfileService.updateProfile(updateDTO);

        assertEquals("Nuevo Local", mockUser.getNombreLocal());
        assertEquals("10:00", mockUser.getHorarioApertura());
        assertEquals("20:00", mockUser.getHorarioCierre());
        assertEquals("1,2,3", mockUser.getDiasAtencion());
        assertEquals("alias.juan", mockUser.getTransferAlias());
        
        verify(userRepository, times(1)).save(mockUser);
        assertNotNull(result);
    }
}
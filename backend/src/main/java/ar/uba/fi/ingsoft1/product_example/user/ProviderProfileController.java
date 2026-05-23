package ar.uba.fi.ingsoft1.product_example.user;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.stream.Collectors;

@RestController
@RequestMapping("/profile")
@Tag(name = "7 - Provider Profile")
@RequiredArgsConstructor
public class ProviderProfileController {

    private final UserRepository userRepository;

    @GetMapping
    public ProviderProfileDTO getProfile() {
        return ProviderProfileDTO.from(getCurrentUser());
    }

    @PutMapping
    public ProviderProfileDTO updateProfile(@Valid @RequestBody ProviderProfileUpdateDTO dto) {
        User user = getCurrentUser();
        user.setNombreLocal(dto.nombreLocal());
        user.setHorarioApertura(dto.horarioApertura());
        user.setHorarioCierre(dto.horarioCierre());
        if (dto.diasAtencion() != null) {
            user.setDiasAtencion(dto.diasAtencion().stream()
                    .map(String::valueOf)
                    .collect(Collectors.joining(",")));
        }
        return ProviderProfileDTO.from(userRepository.save(user));
    }

    private User getCurrentUser() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof JwtUserDetails jwtUser) {
            return userRepository.findByUsername(jwtUser.username())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    }
}
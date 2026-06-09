package ar.uba.fi.ingsoft1.product_example.user.profile.service;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.repository.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.profile.dto.ProviderProfileDTO;
import ar.uba.fi.ingsoft1.product_example.user.profile.dto.ProviderProfileUpdateDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
public class ProviderProfileService {

    private final UserRepository userRepository;

    public ProviderProfileDTO getProfile() {
        return ProviderProfileDTO.from(getCurrentUser());
    }

    public ProviderProfileDTO updateProfile(ProviderProfileUpdateDTO dto) {
        User user = getCurrentUser();
        user.setNombreLocal(dto.nombreLocal());
        user.setHorarioApertura(dto.horarioApertura());
        user.setHorarioCierre(dto.horarioCierre());

        if (dto.diasAtencion() != null) {
            user.setDiasAtencion(dto.diasAtencion().stream()
                    .map(String::valueOf)
                    .collect(Collectors.joining(",")));
        }

        if (dto.horariosPorDia() != null) {
            try {
                var raw = dto.horariosPorDia().entrySet().stream()
                        .collect(Collectors.toMap(
                                e -> String.valueOf(e.getKey()),
                                e -> e.getValue().apertura() + "-" + e.getValue().cierre()
                        ));
                user.setHorariosPorDia(new ObjectMapper().writeValueAsString(raw));
            } catch (Exception ignored) {}
        }

        user.setTransferAlias(dto.transferAlias());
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
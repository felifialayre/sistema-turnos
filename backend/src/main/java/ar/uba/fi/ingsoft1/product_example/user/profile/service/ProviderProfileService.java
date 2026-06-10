package ar.uba.fi.ingsoft1.product_example.user.profile.service;

import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.repository.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.profile.dto.ProviderProfileDTO;
import ar.uba.fi.ingsoft1.product_example.user.profile.dto.ProviderProfileUpdateDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
public class ProviderProfileService {

    private final UserRepository userRepository;
    private final CurrentUserResolver currentUserResolver;

    public ProviderProfileDTO getProfile() {
        return ProviderProfileDTO.from(currentUserResolver.getCurrentUser());
    }

    public ProviderProfileDTO updateProfile(ProviderProfileUpdateDTO dto) {
        User user = currentUserResolver.getCurrentUser();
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
}
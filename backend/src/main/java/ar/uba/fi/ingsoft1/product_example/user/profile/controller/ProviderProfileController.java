package ar.uba.fi.ingsoft1.product_example.user.profile.controller;

import ar.uba.fi.ingsoft1.product_example.user.profile.dto.ProviderProfileDTO;
import ar.uba.fi.ingsoft1.product_example.user.profile.dto.ProviderProfileUpdateDTO;
import ar.uba.fi.ingsoft1.product_example.user.profile.service.ProviderProfileService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/profile")
@Tag(name = "7 - Provider Profile")
@RequiredArgsConstructor
public class ProviderProfileController {

    private final ProviderProfileService providerProfileService;

    @GetMapping
    public ProviderProfileDTO getProfile() {
        return providerProfileService.getProfile();
    }

    @PutMapping
    public ProviderProfileDTO updateProfile(@Valid @RequestBody ProviderProfileUpdateDTO dto) {
        return providerProfileService.updateProfile(dto);
    }
}
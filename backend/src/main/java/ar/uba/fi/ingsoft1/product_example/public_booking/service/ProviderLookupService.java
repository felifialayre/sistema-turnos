package ar.uba.fi.ingsoft1.product_example.public_booking.service;

import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.repository.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;
import ar.uba.fi.ingsoft1.product_example.shared.exception.ResourceNotFoundException;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ProviderLookupService {

    private final UserRepository userRepository;

    public User findBySlug(String slug) {
        return userRepository.findBySlug(UserRole.ADMIN, slug).stream()
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Prestador no encontrado."));
    }
}
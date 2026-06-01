package ar.uba.fi.ingsoft1.product_example.payment;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface WalletRepository extends JpaRepository<Wallet, Long> {
    Optional<Wallet> findByEmail(String email);
    boolean existsByEmail(String email);
}

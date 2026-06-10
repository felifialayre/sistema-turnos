package ar.uba.fi.ingsoft1.product_example.payment.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import ar.uba.fi.ingsoft1.product_example.payment.entity.Wallet;

public interface WalletRepository extends JpaRepository<Wallet, Long> {
    Optional<Wallet> findByEmail(String email);
    boolean existsByEmail(String email);
}
package ar.uba.fi.ingsoft1.product_example.payment;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {
    List<PaymentTransaction> findByPayerEmailOrderByCreatedAtDesc(String email);
}

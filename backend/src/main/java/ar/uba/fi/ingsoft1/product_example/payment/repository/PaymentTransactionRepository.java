package ar.uba.fi.ingsoft1.product_example.payment.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import ar.uba.fi.ingsoft1.product_example.payment.entity.PaymentTransaction;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {
    List<PaymentTransaction> findByPayerEmailOrderByCreatedAtDesc(String email);
}
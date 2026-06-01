package ar.uba.fi.ingsoft1.product_example.payment;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payment_transactions")
@Getter
@Setter
@NoArgsConstructor
public class PaymentTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 64)
    private String externalId = "MOCK-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();

    @Column(nullable = false)
    private String payerEmail;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    /** APPROVED | REJECTED_INSUFFICIENT_FUNDS | REJECTED_OTHER | REJECTED_CARD */
    @Column(nullable = false, length = 40)
    private String status;

    /** APRO | OTHE | FUND | WALLET */
    @Column(length = 10)
    private String simulatedCard;

    private Long appointmentId;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();
}

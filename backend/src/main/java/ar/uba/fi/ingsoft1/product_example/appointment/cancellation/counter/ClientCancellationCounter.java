package ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter;

import ar.uba.fi.ingsoft1.product_example.appointment.CancellationActor;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(
    name = "client_cancellation_counters",
    uniqueConstraints = @UniqueConstraint(columnNames = {"provider_id", "client_email"})
)
@Data
@NoArgsConstructor
public class ClientCancellationCounter {

    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "provider_id", nullable = false)
    private User provider;

    @Column(name = "client_email", nullable = false, length = 255)
    private String clientEmail;

    @Column(nullable = false)
    private int byClient = 0;

    @Column(nullable = false)
    private int byProvider = 0;

    public ClientCancellationCounter(User provider, String clientEmail) {
        this.provider = provider;
        this.clientEmail = clientEmail.toLowerCase().trim();
    }

    public int getTotal() {
        return byClient + byProvider;
    }

    public void increment(CancellationActor cancelledBy) {
        if (cancelledBy == CancellationActor.CLIENT) {
            this.byClient++;
        } else {
            this.byProvider++;
        }
    }
}

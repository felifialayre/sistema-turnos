package ar.uba.fi.ingsoft1.product_example.notification;

import ar.uba.fi.ingsoft1.product_example.user.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByProviderOrderByCreatedAtDesc(User provider);

    List<Notification> findByProviderAndReadFalse(User provider);
}

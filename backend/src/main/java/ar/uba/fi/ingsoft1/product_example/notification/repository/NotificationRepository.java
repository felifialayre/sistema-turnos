package ar.uba.fi.ingsoft1.product_example.notification.repository;

import ar.uba.fi.ingsoft1.product_example.notification.entity.Notification;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByProviderOrderByCreatedAtDesc(User provider);

    List<Notification> findByProviderAndReadFalse(User provider);

    List<Notification> findByTypeAndAppointmentIdAndActionRequiredTrue(String type, Long appointmentId);

    @Modifying
    @Query("DELETE FROM Notification n WHERE n.read = true AND n.createdAt < :cutoff")
    int deleteReadOlderThan(@Param("cutoff") LocalDateTime cutoff);

    @Modifying
    @Query("DELETE FROM Notification n WHERE n.read = false AND n.createdAt < :cutoff")
    int deleteUnreadOlderThan(@Param("cutoff") LocalDateTime cutoff);
}
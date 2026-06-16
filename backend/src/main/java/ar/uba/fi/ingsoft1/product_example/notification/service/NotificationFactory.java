package ar.uba.fi.ingsoft1.product_example.notification.service;

import ar.uba.fi.ingsoft1.product_example.notification.entity.Notification;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneId;

@Component
public class NotificationFactory {

    public Notification create(User provider, String title, String body, String type) {
        Notification n = new Notification();
        n.setProvider(provider);
        n.setTitle(title);
        n.setBody(body);
        n.setType(type);
        n.setRead(false);
        n.setCreatedAt(LocalDateTime.now(ZoneId.of("America/Argentina/Buenos_Aires")));
        n.setActionRequired(false);
        return n;
    }

    public Notification createWithAction(User provider, String title, String body, String type, Long appointmentId) {
        Notification n = create(provider, title, body, type);
        n.setAppointmentId(appointmentId);
        n.setActionRequired(true);
        return n;
    }
}
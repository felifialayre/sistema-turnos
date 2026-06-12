package ar.uba.fi.ingsoft1.product_example.notification.dto;

import java.time.LocalDateTime;

import ar.uba.fi.ingsoft1.product_example.notification.entity.Notification;

public record NotificationDTO(
    String id,
    String title,
    String body,
    LocalDateTime date,
    boolean read,
    String type,
    Long appointmentId,
    boolean actionRequired,
    boolean hasTransferReceipt
) {
    public static NotificationDTO from(Notification notification) {
        return new NotificationDTO(
            String.valueOf(notification.getId()),
            notification.getTitle(),
            notification.getBody(),
            notification.getCreatedAt(),
            notification.isRead(),
            notification.getType(),
            notification.getAppointmentId(),
            notification.isActionRequired(),
            notification.isHasTransferReceipt()
        );
    }
}

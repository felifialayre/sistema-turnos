package ar.uba.fi.ingsoft1.product_example.notification.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

public record AppointmentNotificationContext(
        Long providerId,
        Long appointmentId,
        String clientName,
        String clientLastName,
        String serviceName,
        LocalDate date,
        LocalTime startTime,
        BigDecimal amount
) {
    public static AppointmentNotificationContext of(
            Long providerId,
            Long appointmentId,
            String clientName,
            String clientLastName,
            String serviceName,
            LocalDate date,
            LocalTime startTime
    ) {
        return new AppointmentNotificationContext(
                providerId, appointmentId, clientName, clientLastName,
                serviceName, date, startTime, null
        );
    }
}
package ar.uba.fi.ingsoft1.product_example.notification.listener;

import java.math.BigDecimal;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.PaymentMethod;
import ar.uba.fi.ingsoft1.product_example.appointment.event.AppointmentBlockedDayEvent;
import ar.uba.fi.ingsoft1.product_example.appointment.event.AppointmentBookedEvent;
import ar.uba.fi.ingsoft1.product_example.appointment.event.AppointmentCancelledByClientEvent;
import ar.uba.fi.ingsoft1.product_example.appointment.event.AppointmentCancelledByProviderEvent;
import ar.uba.fi.ingsoft1.product_example.appointment.event.TransferConfirmedEvent;
import ar.uba.fi.ingsoft1.product_example.appointment.event.TransferPendingEvent;
import ar.uba.fi.ingsoft1.product_example.appointment.event.TransferReceiptUploadedEvent;
import ar.uba.fi.ingsoft1.product_example.appointment.event.TransferRejectedEvent;
import ar.uba.fi.ingsoft1.product_example.notification.dto.AppointmentNotificationContext;
import ar.uba.fi.ingsoft1.product_example.notification.service.NotificationService;
import ar.uba.fi.ingsoft1.product_example.telegram.notification.TelegramNotificationService;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class AppointmentNotificationListener {

    private final NotificationService notificationService;
    private final TelegramNotificationService telegramNotificationService;

    @Value("${app.frontend.url:http://localhost:20000}")
    private String frontendUrl;

    @EventListener
    public void onAppointmentBooked(AppointmentBookedEvent event) {
        Appointment a = event.getAppointment();

        if (a.getProvider() != null && !Boolean.TRUE.equals(a.getCreatedManually())) {
            String serviceName = a.getCatalogService() != null ? a.getCatalogService().getName() : null;
            try {
                notificationService.notifyAppointmentBooked(
                        new AppointmentNotificationContext(
                                a.getProvider().getId(),
                                a.getId(),
                                a.getClientName(),
                                a.getClientLastName(),
                                serviceName,
                                a.getDate(),
                                a.getStartTime(),
                                a.getAmountPaid()
                        ),
                        resolvePaymentLabel(a.getPaymentMethod())
                );
            } catch (Exception e) {
                System.err.println("Error notificando reserva confirmada: " + e.getMessage());
            }
        }

        if (a.getClientTelegramChatId() != null) {
            try {
                telegramNotificationService.sendAppointmentConfirmation(
                        a.getClientTelegramChatId(), a, frontendUrl + "/mis-turnos");
            } catch (Exception e) {
                System.err.println("Error TG confirmación turno: " + e.getMessage());
            }
        }
    }

    private static String resolvePaymentLabel(PaymentMethod method) {
        if (method == null) return null;
        return switch (method) {
            case CARD -> "TARJETA";
            case MERCADO_PAGO -> "MERCADO PAGO";
            case CASH -> "EFECTIVO";
            default -> null;
        };
    }

    @EventListener
    public void onTransferPending(TransferPendingEvent event) {
        Appointment a = event.getAppointment();
        BigDecimal declared = event.getDeclaredAmount() != null ? event.getDeclaredAmount() : BigDecimal.ZERO;
        String serviceName = a.getCatalogService() != null ? a.getCatalogService().getName() : null;

        try {
            notificationService.notifyTransferPending(new AppointmentNotificationContext(
                    a.getProvider().getId(),
                    a.getId(),
                    a.getClientName(),
                    a.getClientLastName(),
                    serviceName,
                    a.getDate(),
                    a.getStartTime(),
                    declared
            ));
        } catch (Exception e) {
            System.err.println("Error notificando transferencia pendiente: " + e.getMessage());
        }

        if (a.getClientTelegramChatId() != null) {
            try {
                telegramNotificationService.sendTransferPendingNotice(
                        a.getClientTelegramChatId(), a, frontendUrl + "/mis-turnos");
            } catch (Exception e) {
                System.err.println("Error TG transferencia pendiente: " + e.getMessage());
            }
        }
    }

    @EventListener
    public void onAppointmentCancelledByClient(AppointmentCancelledByClientEvent event) {
        Appointment a = event.getAppointment();
        if (a.getProvider() == null) return;
        String serviceName = a.getCatalogService() != null ? a.getCatalogService().getName() : null;

        try {
            notificationService.notifyAppointmentCancelledByClient(
                    AppointmentNotificationContext.of(
                            a.getProvider().getId(),
                            a.getId(),
                            a.getClientName(),
                            a.getClientLastName(),
                            serviceName,
                            a.getDate(),
                            a.getStartTime()
                    )
            );
        } catch (Exception e) {
            System.err.println("Error notificando cancelaci贸n al prestador: " + e.getMessage());
        }
    }

    @EventListener
    public void onTransferConfirmed(TransferConfirmedEvent event) {
        Appointment a = event.getAppointment();
        try {
            notificationService.resolveTransferNotifications(a.getId());
        } catch (Exception ignored) {}

        if (a.getClientTelegramChatId() != null) {
            try {
                telegramNotificationService.sendTransferConfirmedNotice(
                        a.getClientTelegramChatId(), a, frontendUrl + "/mis-turnos");
            } catch (Exception e) {
                System.err.println("Error TG confirmaci贸n transferencia: " + e.getMessage());
            }
        }
    }

    @EventListener
    public void onTransferRejected(TransferRejectedEvent event) {
        Appointment a = event.getAppointment();
        try {
            notificationService.resolveTransferNotifications(a.getId());
        } catch (Exception ignored) {}

        if (a.getClientTelegramChatId() != null) {
            try {
                String slug = a.getProvider() != null ? a.getProvider().getPublicBookingUrl() : null;
                telegramNotificationService.sendTransferRejectedNotice(
                        a.getClientTelegramChatId(), a, event.getReason(),
                        slug != null ? slug : frontendUrl);
            } catch (Exception e) {
                System.err.println("Error TG rechazo transferencia: " + e.getMessage());
            }
        }
    }

    @EventListener
    public void onAppointmentCancelledByProvider(AppointmentCancelledByProviderEvent event) {
        Appointment a = event.getAppointment();
        if (a.getClientTelegramChatId() == null) return;
        String bookingUrl = a.getProvider() != null ? a.getProvider().getPublicBookingUrl() : frontendUrl;
        try {
            telegramNotificationService.sendCancellationNotice(
                    a.getClientTelegramChatId(), a, bookingUrl != null ? bookingUrl : frontendUrl);
        } catch (Exception e) {
            System.err.println("Error TG cancelaci贸n por prestador: " + e.getMessage());
        }
    }

    @EventListener
    public void onAppointmentBlockedDay(AppointmentBlockedDayEvent event) {
        Appointment a = event.getAppointment();
        if (a.getClientTelegramChatId() == null) return;
        String bookingUrl = a.getProvider() != null ? a.getProvider().getPublicBookingUrl() : frontendUrl;
        try {
            telegramNotificationService.sendCancellationNotice(
                    a.getClientTelegramChatId(), a, bookingUrl != null ? bookingUrl : frontendUrl);
        } catch (Exception e) {
            System.err.println("Error TG bloqueo de jornada: " + e.getMessage());
        }
    }

    @EventListener
    public void onTransferReceiptUploaded(TransferReceiptUploadedEvent event) {
        try {
            notificationService.markReceiptUploaded(event.getAppointmentId());
        } catch (Exception ignored) {}
    }
}

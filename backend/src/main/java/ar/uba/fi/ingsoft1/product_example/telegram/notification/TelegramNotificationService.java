package ar.uba.fi.ingsoft1.product_example.telegram.notification;

import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.telegram.client.TelegramApiClient;
import org.springframework.stereotype.Service;

@Service
public class TelegramNotificationService {

    private final TelegramApiClient apiClient;

    public TelegramNotificationService(TelegramApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public void sendAppointmentConfirmation(Long chatId, Appointment appointment, String cancelUrl) {
        if (chatId == null) return;
        String serviceName = appointment.getCatalogService() != null ? appointment.getCatalogService().getName() : "Servicio";
        String employeeName = appointment.getEmployee() != null ? appointment.getEmployee().getName() : "Asignado automáticamente";

        String message = """
                ¡Reserva Confirmada! 🎉
                
                *Servicio:* %s
                *Fecha:* %s
                *Hora:* %s
                *Empleado Asignado:* %s
                
                Para ver o cancelar tus turnos, ingresá al siguiente link:
                %s
                """.formatted(serviceName, appointment.getDate(), appointment.getStartTime(), employeeName, cancelUrl);

        apiClient.sendMessage(chatId, message);
    }

    public boolean sendTransferPendingNotice(Long chatId, Appointment a, String misTurnosLink) {
        if (chatId == null) return false;
        String serviceName = a.getCatalogService() != null ? a.getCatalogService().getName() : "Servicio";
        String msg = """
                ⏳ *Reserva pendiente de confirmación*
                
                Hola %s, recibimos tu reserva de *%s* para el %s a las %s.
                Elegiste *transferencia bancaria*, así que tu turno queda *pendiente* hasta que el prestador verifique la transferencia.
                
                Podés ver el estado en: %s
                """.formatted(a.getClientName(), serviceName, a.getDate(), a.getStartTime(), misTurnosLink);
                
        return apiClient.sendMessage(chatId, msg);
    }

    public boolean sendTransferConfirmedNotice(Long chatId, Appointment a, String misTurnosLink) {
        if (chatId == null) return false;
        String serviceName = a.getCatalogService() != null ? a.getCatalogService().getName() : "Servicio";
        String msg = """
                ✅ *¡Reserva confirmada!*
                
                Hola %s, el prestador verificó tu transferencia y *confirmó* tu turno de *%s* para el %s a las %s.
                
                Ya podés descargar el comprobante en: %s
                """.formatted(a.getClientName(), serviceName, a.getDate(), a.getStartTime(), misTurnosLink);
                
        return apiClient.sendMessage(chatId, msg);
    }

    public boolean sendTransferRejectedNotice(Long chatId, Appointment a, String reason, String bookingUrl) {
        if (chatId == null) return false;
        String serviceName = a.getCatalogService() != null ? a.getCatalogService().getName() : "Servicio";
        String reasonText = (reason == null || reason.isBlank()) ? "" : " (motivo: " + reason + ")";
        String msg = """
                ❌ *Reserva rechazada*
                
                Hola %s, el prestador no recibió la transferencia para tu turno de *%s* del %s a las %s%s.
                
                Podés volver a reservar acá: %s
                """.formatted(a.getClientName(), serviceName, a.getDate(), a.getStartTime(), reasonText, bookingUrl);
                
        return apiClient.sendMessage(chatId, msg);
    }

    public boolean sendCancellationNotice(Long chatId, Appointment appointment, String bookingUrl) {
        if (chatId == null) return false;
        String serviceName = appointment.getCatalogService() != null ? appointment.getCatalogService().getName() : "Servicio";
        String message = """
                ⚠️ *Turno Cancelado*
                
                Hola %s, te informamos que tu turno para *%s* del día %s a las %s ha sido cancelado por el prestador.
                
                Podés volver a reservar un nuevo turno ingresando a este link:
                %s
                """.formatted(appointment.getClientName(), serviceName, appointment.getDate(), appointment.getStartTime(), bookingUrl);

        return apiClient.sendMessage(chatId, message);
    }
}
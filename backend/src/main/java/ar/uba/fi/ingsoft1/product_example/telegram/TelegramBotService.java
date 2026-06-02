package ar.uba.fi.ingsoft1.product_example.telegram;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRepository;

@Service
public class TelegramBotService {

    private final UserRepository userRepository;
    private final String botToken;
    private final RestTemplate restTemplate;
    private long lastUpdateId = 0;

    public TelegramBotService(UserRepository userRepository, @Value("${telegram.bot.token:}") String botToken) {
        this.userRepository = userRepository;
        this.botToken = botToken;
        this.restTemplate = new RestTemplate();
    }

    public void sendAppointmentConfirmation(Long chatId, Appointment appointment, String cancelUrl) {
        if (chatId == null) return;

        String serviceName = appointment.getCatalogService() != null ? appointment.getCatalogService().getName() : "Servicio";
        String employeeName = appointment.getEmployee() != null ? appointment.getEmployee().getName() : "Asignado automáticamente";

        String message = String.format(
                "¡Reserva Confirmada! 🎉\n\n" +
                "*Servicio:* %s\n" +
                "*Fecha:* %s\n" +
                "*Hora:* %s\n" +
                "*Empleado Asignado:* %s\n\n" +
                "Para ver o cancelar tus turnos, ingresá al siguiente link:\n%s",
                serviceName,
                appointment.getDate().toString(),
                appointment.getStartTime().toString(),
                employeeName,
                cancelUrl
        );

        sendMessage(chatId, message);
    }

    // Periodically checks Telegram for new incoming messages
    @Scheduled(fixedDelay = 2000)
    public void pollTelegramUpdates() {
        if (botToken == null || botToken.isEmpty()) return;

        // Ask Telegram for new incoming messages.
        String url = "https://api.telegram.org/bot" + botToken + "/getUpdates?offset=" + (lastUpdateId + 1) + "&timeout=2";

        try {
            Map<String, Object> response = restTemplate.getForObject(url, Map.class);
            if (response != null && (Boolean) response.get("ok")) {
                List<Map<String, Object>> result = (List<Map<String, Object>>) response.get("result");

                for (Map<String, Object> update : result) {
                    lastUpdateId = ((Number) update.get("update_id")).longValue();

                    if (update.containsKey("message")) {
                        Map<String, Object> message = (Map<String, Object>) update.get("message");
                        if (message.containsKey("text")) {
                            String text = (String) message.get("text");
                            Map<String, Object> chat = (Map<String, Object>) message.get("chat");
                            Long chatId = ((Number) chat.get("id")).longValue();

                            handleIncomingMessage(chatId, text);
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Failed to poll Telegram updates: " + e.getMessage());
        }
    }

        public boolean sendTransferPendingNotice(Long chatId, Appointment a, String misTurnosLink) {
        if (chatId == null) return false;
        String serviceName = a.getCatalogService() != null ? a.getCatalogService().getName() : "Servicio";
        String msg = String.format(
                "⏳ *Reserva pendiente de confirmación*\n\n" +
                "Hola %s, recibimos tu reserva de *%s* para el %s a las %s.\n" +
                "Elegiste *transferencia bancaria*, así que tu turno queda *pendiente* hasta que el prestador verifique la transferencia.\n\n" +
                "Podés ver el estado en: %s",
                a.getClientName(), serviceName, a.getDate(), a.getStartTime(), misTurnosLink);
        return sendMessage(chatId, msg);
    }

    public boolean sendTransferConfirmedNotice(Long chatId, Appointment a, String misTurnosLink) {
        if (chatId == null) return false;
        String serviceName = a.getCatalogService() != null ? a.getCatalogService().getName() : "Servicio";
        String msg = String.format(
                "✅ *¡Reserva confirmada!*\n\n" +
                "Hola %s, el prestador verificó tu transferencia y *confirmó* tu turno de *%s* para el %s a las %s.\n\n" +
                "Ya podés descargar el comprobante en: %s",
                a.getClientName(), serviceName, a.getDate(), a.getStartTime(), misTurnosLink);
        return sendMessage(chatId, msg);
    }

    public boolean sendTransferRejectedNotice(Long chatId, Appointment a, String reason, String bookingUrl) {
        if (chatId == null) return false;
        String serviceName = a.getCatalogService() != null ? a.getCatalogService().getName() : "Servicio";
        String msg = String.format(
                "❌ *Reserva rechazada*\n\n" +
                "Hola %s, el prestador no recibió la transferencia para tu turno de *%s* del %s a las %s%s.\n\n" +
                "Podés volver a reservar acá: %s",
                a.getClientName(), serviceName, a.getDate(), a.getStartTime(),
                (reason == null || reason.isBlank() ? "" : " (motivo: " + reason + ")"),
                bookingUrl);
        return sendMessage(chatId, msg);
    }

    // Processes incoming Telegram messages and generates a response
    private void handleIncomingMessage(Long chatId, String text) {
        String responseText = "¡Hola! Soy el bot de la plataforma. Para comunicarte con un prestador, necesitás usar su link personalizado.";

        // Check if the message is a /start command with a token parameter.
        if (text.startsWith("/start ")) {
            String token = text.replace("/start ", "").trim();
            
            try {
                User provider = userRepository.findByTelegramToken(token).orElse(null);
                if (provider != null) {
                    responseText = "¡Hola! Bienvenido/a a la agenda de *" + provider.getNombre() + "*.\n\n" +
                                   "Podés ver los servicios disponibles y reservar tu turno ingresando a este link:\n" +
                                   provider.getPublicBookingUrl() + "?telegramChatId=" + chatId;
                } else {
                    responseText = "Ups, el link que usaste no corresponde a ningún prestador válido o fue dado de baja.";
                }
            } catch(Exception e) {
               responseText = "Ocurrió un error al procesar tu solicitud. Por favor, intentá directamente desde la web.";
            }
        }
        sendMessage(chatId, responseText);
    }

    // Sends a message to a Telegram chat using the Telegram API
    private boolean sendMessage(Long chatId, String text) {
        String url = "https://api.telegram.org/bot" + botToken + "/sendMessage";
        Map<String, Object> body = Map.of(
                "chat_id", chatId,
                "text", text,
                "parse_mode", "Markdown"
        );

        try {
            restTemplate.postForObject(url, body, Map.class);
            return true;
        } catch (Exception e) {
            System.err.println("Failed to send Telegram message: " + e.getMessage());
            return false;
        }
    }

    public boolean sendCancellationNotice(Long chatId, Appointment appointment, String bookingUrl) {
        if (chatId == null) return false;

        String serviceName = appointment.getCatalogService() != null ? appointment.getCatalogService().getName() : "Servicio";

        String message = String.format(
                "⚠️ *Turno Cancelado*\n\n" +
                "Hola %s, te informamos que tu turno para *%s* del día %s a las %s ha sido cancelado por el prestador.\n\n" +
                "Podés volver a reservar un nuevo turno ingresando a este link:\n%s",
                appointment.getClientName(),
                serviceName,
                appointment.getDate().toString(),
                appointment.getStartTime().toString(),
                bookingUrl
        );

        return sendMessage(chatId, message);
    }
}

package ar.uba.fi.ingsoft1.product_example.telegram;

import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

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

    // Periodically checks Telegram for new incoming messages
    @Scheduled(fixedDelay = 2000)
    public void pollTelegramUpdates() {
        if (botToken == null || botToken.isEmpty()) return;

        //We ask Telegram if there are new messages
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
            System.err.println("Error consultando a Telegram: " + e.getMessage());
        }
    }

    // Processes incoming Telegram messages and generates a response
    private void handleIncomingMessage(Long chatId, String text) {
        String responseText = "¡Hola! Soy el bot de la plataforma. Para comunicarte con un prestador, necesitás usar su link personalizado.";

        //We check if the message is a /start command with parameter
        if (text.startsWith("/start ")) {
            String token = text.replace("/start ", "").trim();
            
            try {
                //We look for the lender by its token
                User prestador = userRepository.findByTelegramToken(token).orElse(null);                
                if (prestador != null) {
                    responseText = "¡Hola! Bienvenido/a a la agenda de *" + prestador.getNombre() + "*.\n\n" +
                                   "Podés ver los servicios disponibles y reservar tu turno ingresando a este link:\n" +
                                   prestador.getPublicBookingUrl();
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
    private void sendMessage(Long chatId, String text) {
        String url = "https://api.telegram.org/bot" + botToken + "/sendMessage";
        Map<String, Object> body = Map.of(
                "chat_id", chatId,
                "text", text,
                "parse_mode", "Markdown"
        );

        try {
            restTemplate.postForObject(url, body, Map.class);
        } catch (Exception e) {
            System.err.println("Error enviando mensaje de Telegram: " + e.getMessage());
        }
    }
}
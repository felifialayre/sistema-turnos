package ar.uba.fi.ingsoft1.product_example.telegram.client;

import ar.uba.fi.ingsoft1.product_example.telegram.config.TelegramProperties;
import ar.uba.fi.ingsoft1.product_example.telegram.dto.TelegramUpdateDTO;
import ar.uba.fi.ingsoft1.product_example.telegram.dto.TelegramUpdateResponseDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@Component
public class TelegramApiClient {

    private static final Logger log = LoggerFactory.getLogger(TelegramApiClient.class);
    private final RestClient restClient;
    private final String botToken;

    public TelegramApiClient(TelegramProperties properties) {
        this.botToken = properties.token();        
        this.restClient = RestClient.builder()
                .baseUrl("https://api.telegram.org/bot" + (botToken != null ? botToken : ""))
                .build();
    }

    public List<TelegramUpdateDTO> getUpdates(long offset) {
        if (botToken == null || botToken.isBlank()) return Collections.emptyList();

        try {
            TelegramUpdateResponseDTO response = restClient.get()
                    .uri(uriBuilder -> uriBuilder.path("/getUpdates")
                            .queryParam("offset", offset)
                            .queryParam("timeout", 2)
                            .build())
                    .retrieve()
                    .body(TelegramUpdateResponseDTO.class);

            return response != null && response.ok() ? response.result() : Collections.emptyList();
        } catch (Exception e) {
            log.error("Error al consultar updates de Telegram", e);
            return Collections.emptyList();
        }
    }

    public boolean sendMessage(Long chatId, String text) {
        if (chatId == null || botToken == null || botToken.isBlank()) return false;

        try {
            restClient.post()
                    .uri("/sendMessage")
                    .body(Map.of(
                            "chat_id", chatId,
                            "text", text,
                            "parse_mode", "Markdown"
                    ))
                    .retrieve()
                    .toBodilessEntity();
            return true;
        } catch (Exception e) {
            log.error("Error al enviar mensaje a Telegram. ChatID: {}", chatId, e);
            return false;
        }
    }
}
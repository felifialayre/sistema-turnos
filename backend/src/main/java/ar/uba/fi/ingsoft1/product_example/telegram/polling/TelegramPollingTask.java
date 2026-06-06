package ar.uba.fi.ingsoft1.product_example.telegram.polling;

import ar.uba.fi.ingsoft1.product_example.telegram.client.TelegramApiClient;
import ar.uba.fi.ingsoft1.product_example.telegram.command.CommandHandler;
import ar.uba.fi.ingsoft1.product_example.telegram.dto.TelegramUpdateDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import jakarta.annotation.PostConstruct;

import java.util.List;

@Component
public class TelegramPollingTask {

    private static final Logger log = LoggerFactory.getLogger(TelegramPollingTask.class);

    private final TelegramApiClient apiClient;
    private final CommandHandler commandHandler;
    private long lastUpdateId = 0;
    private boolean initialized = false;

    public TelegramPollingTask(TelegramApiClient apiClient, CommandHandler commandHandler) {
        this.apiClient = apiClient;
        this.commandHandler = commandHandler;
    }

    @PostConstruct
    public void initialize() {
        try {
            var updates = apiClient.getUpdates(0);
            if (!updates.isEmpty()) {
                lastUpdateId = updates.get(updates.size() - 1).updateId();
            }
        } catch (Exception e) {
            log.warn("No se pudo inicializar el offset de Telegram: {}", e.getMessage());
        } finally {
            initialized = true;
        }
    }

    @Scheduled(fixedDelay = 2000)
    public void pollTelegramUpdates() {
        if (!initialized) return;
        try {
            var updates = apiClient.getUpdates(lastUpdateId + 1);
            for (var update : updates) {
                lastUpdateId = update.updateId();
                if (update.message() != null && update.message().text() != null) {
                    Long chatId = update.message().chat().id();
                    String text = update.message().text();
                    commandHandler.handle(chatId, text);
                }
            }
        } catch (Exception e) {
            log.error("Fallo temporal de red al consultar Telegram: {}", e.getMessage());
        }
    }
}
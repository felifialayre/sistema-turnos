package ar.uba.fi.ingsoft1.product_example.telegram.command.impl;

import ar.uba.fi.ingsoft1.product_example.telegram.client.TelegramApiClient;
import ar.uba.fi.ingsoft1.product_example.telegram.command.TelegramCommand;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class UnknownCommand implements TelegramCommand {

    private final TelegramApiClient apiClient;

    public UnknownCommand(TelegramApiClient apiClient) {
        this.apiClient = apiClient;
    }

    @Override
    public boolean supports(String text) {
        return true;
    }

    @Override
    public void execute(Long chatId, String text) {
        String responseText = "¡Hola! Soy el bot de la plataforma. Para comunicarte con un prestador, necesitás usar su link personalizado.";
        apiClient.sendMessage(chatId, responseText);
    }
}
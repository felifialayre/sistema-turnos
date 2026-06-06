package ar.uba.fi.ingsoft1.product_example.telegram.command.impl;

import ar.uba.fi.ingsoft1.product_example.telegram.client.TelegramApiClient;
import ar.uba.fi.ingsoft1.product_example.telegram.command.TelegramCommand;
import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRepository;
import org.springframework.stereotype.Component;

@Component
public class StartCommand implements TelegramCommand {

    private final UserRepository userRepository;
    private final TelegramApiClient apiClient;

    public StartCommand(UserRepository userRepository, TelegramApiClient apiClient) {
        this.userRepository = userRepository;
        this.apiClient = apiClient;
    }

    @Override
    public boolean supports(String text) {
        return text != null && text.startsWith("/start");
    }

    @Override
    public void execute(Long chatId, String text) {
    String[] parts = text.trim().split("\\s+", 2);
    String token = parts.length > 1 ? parts[1].trim() : "";

    if (token.isEmpty()) {
        apiClient.sendMessage(chatId, "¡Hola! Soy el bot de la plataforma. Para comunicarte con un prestador, necesitás usar su link personalizado.");
        return;
    }

    try {
        userRepository.findByTelegramToken(token).ifPresentOrElse(
                provider -> sendWelcomeMessage(chatId, provider),
                () -> apiClient.sendMessage(chatId, "Ups, el link que usaste no corresponde a ningún prestador válido o fue dado de baja.")
        );
    } catch (Exception e) {
        apiClient.sendMessage(chatId, "Ocurrió un error al procesar tu solicitud. Por favor, intentá directamente desde la web.");
    }
}

    private void sendWelcomeMessage(Long chatId, User provider) {
        String message = """
                ¡Hola! Bienvenido/a a la agenda de *%s*.
                
                Podés ver los servicios disponibles y reservar tu turno ingresando a este link:
                %s?telegramChatId=%d
                """.formatted(provider.getNombre(), provider.getPublicBookingUrl(), chatId);

        apiClient.sendMessage(chatId, message);
    }
}
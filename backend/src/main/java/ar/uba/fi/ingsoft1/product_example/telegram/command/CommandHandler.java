package ar.uba.fi.ingsoft1.product_example.telegram.command;

import org.springframework.stereotype.Component;
import java.util.List;

@Component
public class CommandHandler {

    private final List<TelegramCommand> commands;

    public CommandHandler(List<TelegramCommand> commands) {
        this.commands = commands;
    }

    public void handle(Long chatId, String text) {
        commands.stream()
                .filter(cmd -> cmd.supports(text))
                .findFirst()
                .ifPresent(cmd -> cmd.execute(chatId, text));
    }
}
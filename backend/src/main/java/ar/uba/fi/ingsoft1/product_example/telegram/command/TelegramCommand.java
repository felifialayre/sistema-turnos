package ar.uba.fi.ingsoft1.product_example.telegram.command;

public interface TelegramCommand {
    boolean supports(String text);
    void execute(Long chatId, String text);
}
package ar.uba.fi.ingsoft1.product_example.telegram.command.impl;

import ar.uba.fi.ingsoft1.product_example.telegram.client.TelegramApiClient;
import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StartCommandTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private TelegramApiClient apiClient;

    @InjectMocks
    private StartCommand startCommand;

    @Test
    void supportsReturnsTrueOnlyForStartCommand() {
        assertTrue(startCommand.supports("/start someToken"));
        assertTrue(startCommand.supports("/start"));
        assertFalse(startCommand.supports("/ayuda"));
        assertFalse(startCommand.supports(null));
        assertFalse(startCommand.supports("Hola bot"));
    }

    @Test
    void executeWithValidTokenSendsWelcomeMessageAndBookingLink() {
        User provider = new User();
        provider.setNombre("Juan");
        provider.setPublicBookingUrl("http://localhost:5173/reservar/prestador");

        when(userRepository.findByTelegramToken("validToken")).thenReturn(Optional.of(provider));

        startCommand.execute(123456L, "/start validToken");

        verify(apiClient).sendMessage(eq(123456L), argThat(text ->
                text.contains("Juan") &&
                text.contains("http://localhost:5173/reservar/prestador")
        ));
    }

    @Test
    void executeWithInvalidTokenSendsErrorMessage() {
        when(userRepository.findByTelegramToken("invalidToken")).thenReturn(Optional.empty());

        startCommand.execute(123456L, "/start invalidToken");

        verify(apiClient).sendMessage(eq(123456L), argThat(text ->
                text.contains("Ups, el link no corresponde")
        ));
    }

    @Test
    void executeWithMissingTokenHandlesGracefully() {
        when(userRepository.findByTelegramToken("")).thenReturn(Optional.empty());

        startCommand.execute(123456L, "/start ");

        verify(apiClient).sendMessage(eq(123456L), argThat(text ->
                text.contains("Ups, el link no corresponde")
        ));
    }

    @Test
    void executeHandlesExceptionInUserRepositoryGracefully() {
        when(userRepository.findByTelegramToken("errorToken"))
                .thenThrow(new RuntimeException("Database timeout"));

        startCommand.execute(123456L, "/start errorToken");

        verify(apiClient).sendMessage(eq(123456L), argThat(text ->
                text.contains("error al procesar") &&
                text.contains("web")
        ));
    }
}
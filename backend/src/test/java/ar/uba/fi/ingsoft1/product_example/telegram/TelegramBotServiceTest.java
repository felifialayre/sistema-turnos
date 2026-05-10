package ar.uba.fi.ingsoft1.product_example.telegram;

import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class TelegramBotServiceTest {

    private UserRepository userRepository;
    private RestTemplate restTemplate;
    private TelegramBotService telegramBotService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        restTemplate = mock(RestTemplate.class);
        
        // We initialized the service with a fake token
        telegramBotService = new TelegramBotService(userRepository, "dummy_bot_token");

        // We injected the mocked RestTemplate to intercept calls to Telegram
        ReflectionTestUtils.setField(telegramBotService, "restTemplate", restTemplate);
    }

    @Test
    void botRespondsWithBookingLinkForValidToken() {
        // 1. Prepare the simulated user
        User mockUser = new User("prestador@mail.com", "pass", UserRole.ADMIN, "Juan", "Peluquería");
        mockUser.setPublicBookingUrl("http://localhost:5173/reservar/prestador");
        when(userRepository.findByTelegramToken("tokenValido")).thenReturn(Optional.of(mockUser));

        // 2. Simulate Telegram's response notifying a new message "/start tokenValido"
        Map<String, Object> update = Map.of(
                "update_id", 1,
                "message", Map.of(
                        "text", "/start tokenValido",
                        "chat", Map.of("id", 123456L)
                )
        );
        Map<String, Object> telegramResponse = Map.of(
                "ok", true,
                "result", List.of(update)
        );
        when(restTemplate.getForObject(anyString(), eq(Map.class))).thenReturn(telegramResponse);

        // 3. Execute the action
        telegramBotService.pollTelegramUpdates();

        // 4. Verify that the correct message was sent with the link and provider name
        verify(restTemplate).postForObject(
                contains("sendMessage"),
                argThat((Map<String, Object> req) -> {
                    String text = (String) req.get("text");
                    return req.get("chat_id").equals(123456L) &&
                           text.contains("Juan") &&
                           text.contains("http://localhost:5173/reservar/prestador");
                }),
                eq(Map.class)
        );
    }

    @Test
    void botRespondsWithErrorForInvalidToken() {
        // 1. Simulate that the token does not correspond to any provider
        when(userRepository.findByTelegramToken("tokenInvalido")).thenReturn(Optional.empty());

        // 2. Simulate the Telegram message
        Map<String, Object> update = Map.of(
                "update_id", 2,
                "message", Map.of(
                        "text", "/start tokenInvalido",
                        "chat", Map.of("id", 123456L)
                )
        );
        Map<String, Object> telegramResponse = Map.of(
                "ok", true,
                "result", List.of(update)
        );
        when(restTemplate.getForObject(anyString(), eq(Map.class))).thenReturn(telegramResponse);

        // 3. Execute the action
        telegramBotService.pollTelegramUpdates();

        // 4. Verify friendly error response
        verify(restTemplate).postForObject(
                contains("sendMessage"),
                argThat((Map<String, Object> req) -> {
                    String text = (String) req.get("text");
                    return req.get("chat_id").equals(123456L) &&
                           text.contains("Ups, el link que usaste no corresponde");
                }),
                eq(Map.class)
        );
    }

    @Test
    void botHandlesMissingTokenGracefully() {
        // Simulate that the user clicks the bot and sends only /start without parameter
        Map<String, Object> update = Map.of(
                "update_id", 3,
                "message", Map.of(
                        "text", "/start ",
                        "chat", Map.of("id", 123456L)
                )
        );
        Map<String, Object> telegramResponse = Map.of("ok", true, "result", List.of(update));
        when(restTemplate.getForObject(anyString(), eq(Map.class))).thenReturn(telegramResponse);
        when(userRepository.findByTelegramToken("")).thenReturn(Optional.empty());

        telegramBotService.pollTelegramUpdates();

        // The bot should respond the same as for an invalid token
        verify(restTemplate).postForObject(
                contains("sendMessage"),
                argThat((Map<String, Object> req) -> {
                    String text = (String) req.get("text");
                    return text.contains("Ups, el link que usaste no corresponde");
                }),
                eq(Map.class)
        );
    }

    @Test
    void botDoesNotFailIfSendingMessageThrowsException() {
        // Same steps: valid token
        User mockUser = new User("prestador@mail.com", "pass", UserRole.ADMIN, "Juan", "Peluquería");
        mockUser.setPublicBookingUrl("http://localhost:5173/reservar/prestador");
        when(userRepository.findByTelegramToken("tokenValido")).thenReturn(Optional.of(mockUser));

        Map<String, Object> update = Map.of(
                "update_id", 4,
                "message", Map.of(
                        "text", "/start tokenValido",
                        "chat", Map.of("id", 123456L)
                )
        );
        Map<String, Object> telegramResponse = Map.of("ok", true, "result", List.of(update));
        when(restTemplate.getForObject(anyString(), eq(Map.class))).thenReturn(telegramResponse);

        // Force a failure to send the message back (e.g. network failure)
        when(restTemplate.postForObject(anyString(), any(Map.class), eq(Map.class)))
                .thenThrow(new RuntimeException("Simulated Network Error"));

        // The test verifies that the flow does not burst (assertDoesNotThrow). 
        // The client will be able to continue accessing via the web because this runs asynchronously.
        assertDoesNotThrow(() -> telegramBotService.pollTelegramUpdates());
    }
}
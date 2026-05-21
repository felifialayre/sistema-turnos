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
        
        telegramBotService = new TelegramBotService(userRepository, "dummy_bot_token");

        ReflectionTestUtils.setField(telegramBotService, "restTemplate", restTemplate);
    }

    @Test
    void botRespondsWithBookingLinkForValidToken() {
        User provider = new User("prestador@mail.com", "pass", UserRole.ADMIN, "Juan", null, "Peluquería");
        provider.setPublicBookingUrl("http://localhost:5173/reservar/prestador");
        when(userRepository.findByTelegramToken("validToken")).thenReturn(Optional.of(provider));

        Map<String, Object> update = Map.of(
                "update_id", 1,
                "message", Map.of(
                        "text", "/start validToken",
                        "chat", Map.of("id", 123456L)
                )
        );
        Map<String, Object> telegramResponse = Map.of(
                "ok", true,
                "result", List.of(update)
        );
        when(restTemplate.getForObject(anyString(), eq(Map.class))).thenReturn(telegramResponse);

        telegramBotService.pollTelegramUpdates();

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
        when(userRepository.findByTelegramToken("invalidToken")).thenReturn(Optional.empty());

        Map<String, Object> update = Map.of(
                "update_id", 2,
                "message", Map.of(
                        "text", "/start invalidToken",
                        "chat", Map.of("id", 123456L)
                )
        );
        Map<String, Object> telegramResponse = Map.of(
                "ok", true,
                "result", List.of(update)
        );
        when(restTemplate.getForObject(anyString(), eq(Map.class))).thenReturn(telegramResponse);

        telegramBotService.pollTelegramUpdates();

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
        User provider = new User("prestador@mail.com", "pass", UserRole.ADMIN, "Juan", null, "Peluquería");
        provider.setPublicBookingUrl("http://localhost:5173/reservar/prestador");
        when(userRepository.findByTelegramToken("validToken")).thenReturn(Optional.of(provider));

        Map<String, Object> update = Map.of(
                "update_id", 4,
                "message", Map.of(
                        "text", "/start validToken",
                        "chat", Map.of("id", 123456L)
                )
        );
        Map<String, Object> telegramResponse = Map.of("ok", true, "result", List.of(update));
        when(restTemplate.getForObject(anyString(), eq(Map.class))).thenReturn(telegramResponse);

        when(restTemplate.postForObject(anyString(), any(Map.class), eq(Map.class)))
                .thenThrow(new RuntimeException("Simulated Network Error"));

        assertDoesNotThrow(() -> telegramBotService.pollTelegramUpdates());
    }
}

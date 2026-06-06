package ar.uba.fi.ingsoft1.product_example.telegram;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.UserRole;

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

    // ==================== NEW TESTS FOR sendAppointmentConfirmation ====================

    @Test
    void sendAppointmentConfirmationSendsCorrectMessage() {
        Appointment appointment = createMockAppointment();

        telegramBotService.sendAppointmentConfirmation(123456L, appointment, "http://localhost/mis-turnos");

        verify(restTemplate).postForObject(
                contains("sendMessage"),
                argThat((Map<String, Object> req) -> {
                    String text = (String) req.get("text");
                    return req.get("chat_id").equals(123456L) &&
                           text.contains("Reserva Confirmada") &&
                           text.contains("Corte de pelo") &&
                           text.contains("2026-06-01") &&
                           text.contains("10:00") &&
                           text.contains("Carlos") &&
                           text.contains("http://localhost/mis-turnos");
                }),
                eq(Map.class)
        );
    }

    @Test
    void sendAppointmentConfirmationDoesNothingWhenChatIdIsNull() {
        Appointment appointment = createMockAppointment();

        telegramBotService.sendAppointmentConfirmation(null, appointment, "http://localhost/mis-turnos");

        verify(restTemplate, never()).postForObject(anyString(), any(), any());
    }

    @Test
    void sendAppointmentConfirmationHandlesNullService() {
        Appointment appointment = new Appointment();
        appointment.setId(1L);
        appointment.setCatalogService(null);
        appointment.setEmployee(null);
        appointment.setDate(LocalDate.of(2026, 6, 1));
        appointment.setStartTime(LocalTime.of(10, 0));

        telegramBotService.sendAppointmentConfirmation(123456L, appointment, "http://localhost/mis-turnos");

        verify(restTemplate).postForObject(
                contains("sendMessage"),
                argThat((Map<String, Object> req) -> {
                    String text = (String) req.get("text");
                    return text.contains("Servicio") &&
                           text.contains("Asignado automáticamente");
                }),
                eq(Map.class)
        );
    }

    @Test
    void sendAppointmentConfirmationHandlesNullEmployee() {
        CatalogService service = new CatalogService();
        service.setId(1L);
        service.setName("Manicura");

        Appointment appointment = new Appointment();
        appointment.setId(1L);
        appointment.setCatalogService(service);
        appointment.setEmployee(null);
        appointment.setDate(LocalDate.of(2026, 6, 1));
        appointment.setStartTime(LocalTime.of(14, 30));

        telegramBotService.sendAppointmentConfirmation(999L, appointment, "http://test/turnos");

        verify(restTemplate).postForObject(
                contains("sendMessage"),
                argThat((Map<String, Object> req) -> {
                    String text = (String) req.get("text");
                    return text.contains("Manicura") &&
                           text.contains("Asignado automáticamente");
                }),
                eq(Map.class)
        );
    }

    @Test
    void sendAppointmentConfirmationUsesMarkdownParseMode() {
        Appointment appointment = createMockAppointment();

        telegramBotService.sendAppointmentConfirmation(123456L, appointment, "http://localhost/turnos");

        verify(restTemplate).postForObject(
                anyString(),
                argThat((Map<String, Object> req) ->
                    "Markdown".equals(req.get("parse_mode"))
                ),
                eq(Map.class)
        );
    }

    // ==================== NEW TESTS FOR sendCancellationNotice ====================

    @Test
    void sendCancellationNoticeSendsCorrectMessage() {
        Appointment appointment = createMockAppointment();
        appointment.setClientName("María");

        boolean result = telegramBotService.sendCancellationNotice(123456L, appointment, "http://localhost/reservar");

        assertTrue(result);
        verify(restTemplate).postForObject(
                contains("sendMessage"),
                argThat((Map<String, Object> req) -> {
                    String text = (String) req.get("text");
                    return req.get("chat_id").equals(123456L) &&
                           text.contains("Turno Cancelado") &&
                           text.contains("María") &&
                           text.contains("Corte de pelo") &&
                           text.contains("2026-06-01") &&
                           text.contains("10:00") &&
                           text.contains("http://localhost/reservar");
                }),
                eq(Map.class)
        );
    }

    @Test
    void sendCancellationNoticeReturnsFalseWhenChatIdIsNull() {
        Appointment appointment = createMockAppointment();

        boolean result = telegramBotService.sendCancellationNotice(null, appointment, "http://localhost/reservar");

        assertFalse(result);
        verify(restTemplate, never()).postForObject(anyString(), any(), any());
    }

    @Test
    void sendCancellationNoticeHandlesNullService() {
        Appointment appointment = new Appointment();
        appointment.setId(1L);
        appointment.setCatalogService(null);
        appointment.setClientName("Pedro");
        appointment.setDate(LocalDate.of(2026, 6, 1));
        appointment.setStartTime(LocalTime.of(10, 0));

        boolean result = telegramBotService.sendCancellationNotice(123456L, appointment, "http://localhost/reservar");

        assertTrue(result);
        verify(restTemplate).postForObject(
                contains("sendMessage"),
                argThat((Map<String, Object> req) -> {
                    String text = (String) req.get("text");
                    return text.contains("Pedro") &&
                           text.contains("Servicio");
                }),
                eq(Map.class)
        );
    }

    @Test
    void sendCancellationNoticeReturnsFalseOnException() {
        Appointment appointment = createMockAppointment();
        
        when(restTemplate.postForObject(anyString(), any(Map.class), eq(Map.class)))
                .thenThrow(new RuntimeException("Network error"));

        boolean result = telegramBotService.sendCancellationNotice(123456L, appointment, "http://localhost/reservar");

        assertFalse(result);
    }

    @Test
    void sendCancellationNoticeUsesMarkdownParseMode() {
        Appointment appointment = createMockAppointment();
        appointment.setClientName("Ana");

        telegramBotService.sendCancellationNotice(123456L, appointment, "http://localhost/reservar");

        verify(restTemplate).postForObject(
                anyString(),
                argThat((Map<String, Object> req) ->
                    "Markdown".equals(req.get("parse_mode"))
                ),
                eq(Map.class)
        );
    }

    // ==================== NEW TESTS FOR pollTelegramUpdates edge cases ====================

    @Test
    void pollTelegramUpdatesDoesNothingWhenBotTokenIsEmpty() {
        TelegramBotService serviceWithEmptyToken = new TelegramBotService(userRepository, "");

        serviceWithEmptyToken.pollTelegramUpdates();

        verify(restTemplate, never()).getForObject(anyString(), any());
    }

    @Test
    void pollTelegramUpdatesDoesNothingWhenBotTokenIsNull() {
        TelegramBotService serviceWithNullToken = new TelegramBotService(userRepository, null);

        serviceWithNullToken.pollTelegramUpdates();

        verify(restTemplate, never()).getForObject(anyString(), any());
    }

    @Test
    void pollTelegramUpdatesHandlesEmptyResultList() {
        Map<String, Object> telegramResponse = Map.of("ok", true, "result", List.of());
        when(restTemplate.getForObject(anyString(), eq(Map.class))).thenReturn(telegramResponse);

        assertDoesNotThrow(() -> telegramBotService.pollTelegramUpdates());
        verify(restTemplate, never()).postForObject(anyString(), any(), any());
    }

    @Test
    void pollTelegramUpdatesHandlesNullResponse() {
        when(restTemplate.getForObject(anyString(), eq(Map.class))).thenReturn(null);

        assertDoesNotThrow(() -> telegramBotService.pollTelegramUpdates());
    }

    @Test
    void pollTelegramUpdatesHandlesOkFalseResponse() {
        Map<String, Object> telegramResponse = Map.of("ok", false);
        when(restTemplate.getForObject(anyString(), eq(Map.class))).thenReturn(telegramResponse);

        assertDoesNotThrow(() -> telegramBotService.pollTelegramUpdates());
        verify(restTemplate, never()).postForObject(anyString(), any(), any());
    }

    @Test
    void pollTelegramUpdatesHandlesMessageWithoutText() {
        Map<String, Object> update = Map.of(
                "update_id", 5,
                "message", Map.of(
                        "chat", Map.of("id", 123456L)
                )
        );
        Map<String, Object> telegramResponse = Map.of("ok", true, "result", List.of(update));
        when(restTemplate.getForObject(anyString(), eq(Map.class))).thenReturn(telegramResponse);

        assertDoesNotThrow(() -> telegramBotService.pollTelegramUpdates());
        verify(restTemplate, never()).postForObject(anyString(), any(), any());
    }

    @Test
    void pollTelegramUpdatesHandlesUpdateWithoutMessage() {
        Map<String, Object> update = Map.of("update_id", 6);
        Map<String, Object> telegramResponse = Map.of("ok", true, "result", List.of(update));
        when(restTemplate.getForObject(anyString(), eq(Map.class))).thenReturn(telegramResponse);

        assertDoesNotThrow(() -> telegramBotService.pollTelegramUpdates());
        verify(restTemplate, never()).postForObject(anyString(), any(), any());
    }

    @Test
    void pollTelegramUpdatesHandlesRegularMessageNotStartCommand() {
        Map<String, Object> update = Map.of(
                "update_id", 7,
                "message", Map.of(
                        "text", "Hola, quiero reservar",
                        "chat", Map.of("id", 123456L)
                )
        );
        Map<String, Object> telegramResponse = Map.of("ok", true, "result", List.of(update));
        when(restTemplate.getForObject(anyString(), eq(Map.class))).thenReturn(telegramResponse);

        telegramBotService.pollTelegramUpdates();

        verify(restTemplate).postForObject(
                contains("sendMessage"),
                argThat((Map<String, Object> req) -> {
                    String text = (String) req.get("text");
                    return text.contains("Soy el bot de la plataforma") &&
                           text.contains("link personalizado");
                }),
                eq(Map.class)
        );
    }

    @Test
    void pollTelegramUpdatesHandlesExceptionDuringFetch() {
        when(restTemplate.getForObject(anyString(), eq(Map.class)))
                .thenThrow(new RuntimeException("Connection refused"));

        assertDoesNotThrow(() -> telegramBotService.pollTelegramUpdates());
    }

    @Test
    void pollTelegramUpdatesHandlesExceptionInUserRepository() {
        Map<String, Object> update = Map.of(
                "update_id", 8,
                "message", Map.of(
                        "text", "/start someToken",
                        "chat", Map.of("id", 123456L)
                )
        );
        Map<String, Object> telegramResponse = Map.of("ok", true, "result", List.of(update));
        when(restTemplate.getForObject(anyString(), eq(Map.class))).thenReturn(telegramResponse);
        when(userRepository.findByTelegramToken("someToken"))
                .thenThrow(new RuntimeException("Database error"));

        telegramBotService.pollTelegramUpdates();

        verify(restTemplate).postForObject(
                contains("sendMessage"),
                argThat((Map<String, Object> req) -> {
                    String text = (String) req.get("text");
                    return text.contains("error al procesar");
                }),
                eq(Map.class)
        );
    }

    @Test
    void sendTransferPendingNoticeReturnsFalseAndDoesNotPostWhenChatIdNull() {
        Appointment appointment = createMockAppointment();

        boolean sent = telegramBotService.sendTransferPendingNotice(null, appointment, "http://localhost:20000/mis-turnos");

        assertFalse(sent);
        verify(restTemplate, never()).postForObject(anyString(), any(), any());
    }

    @Test
    void sendTransferPendingNoticeIncludesServiceDateTimeAndLink() {
        Appointment appointment = createMockAppointment();
        when(restTemplate.postForObject(contains("sendMessage"), any(), eq(Map.class)))
                .thenReturn(Map.of("ok", true));

        telegramBotService.sendTransferPendingNotice(123456L, appointment, "http://localhost:20000/mis-turnos");

        verify(restTemplate).postForObject(
                contains("sendMessage"),
                argThat((Map<String, Object> req) -> {
                    String text = (String) req.get("text");
                    return req.get("chat_id").equals(123456L)
                            && text.contains("Corte de pelo")
                            && text.contains("2026-06-01")
                            && text.contains("10:00")
                            && text.contains("http://localhost:20000/mis-turnos")
                            && text.contains("pendiente");
                }),
                eq(Map.class)
        );
    }

    @Test
    void sendTransferConfirmedNoticeReturnsFalseWhenChatIdNull() {
        Appointment appointment = createMockAppointment();

        boolean sent = telegramBotService.sendTransferConfirmedNotice(null, appointment, "http://localhost:20000/mis-turnos");

        assertFalse(sent);
        verify(restTemplate, never()).postForObject(anyString(), any(), any());
    }

    @Test
    void sendTransferConfirmedNoticeIncludesServiceDateTimeAndMisTurnosLink() {
        Appointment appointment = createMockAppointment();
        when(restTemplate.postForObject(contains("sendMessage"), any(), eq(Map.class)))
                .thenReturn(Map.of("ok", true));

        telegramBotService.sendTransferConfirmedNotice(123456L, appointment, "http://localhost:20000/mis-turnos");

        verify(restTemplate).postForObject(
                contains("sendMessage"),
                argThat((Map<String, Object> req) -> {
                    String text = (String) req.get("text");
                    return req.get("chat_id").equals(123456L)
                            && text.contains("Reserva confirmada")
                            && text.contains("Corte de pelo")
                            && text.contains("2026-06-01")
                            && text.contains("10:00")
                            && text.contains("http://localhost:20000/mis-turnos");
                }),
                eq(Map.class)
        );
    }

    @Test
    void sendTransferConfirmedNoticeFallsBackToServicioWhenCatalogServiceNull() {
        Appointment appointment = createMockAppointment();
        appointment.setCatalogService(null);
        when(restTemplate.postForObject(contains("sendMessage"), any(), eq(Map.class)))
                .thenReturn(Map.of("ok", true));

        telegramBotService.sendTransferConfirmedNotice(123456L, appointment, "http://localhost:20000/mis-turnos");

        verify(restTemplate).postForObject(
                contains("sendMessage"),
                argThat((Map<String, Object> req) -> ((String) req.get("text")).contains("Servicio")),
                eq(Map.class)
        );
    }

    @Test
    void sendTransferRejectedNoticeReturnsFalseWhenChatIdNull() {
        Appointment appointment = createMockAppointment();

        boolean sent = telegramBotService.sendTransferRejectedNotice(null, appointment, "no encontré", "http://localhost:20000/reservar/x");

        assertFalse(sent);
        verify(restTemplate, never()).postForObject(anyString(), any(), any());
    }

    @Test
    void sendTransferRejectedNoticeIncludesReasonWhenPresent() {
        Appointment appointment = createMockAppointment();
        when(restTemplate.postForObject(contains("sendMessage"), any(), eq(Map.class)))
                .thenReturn(Map.of("ok", true));

        telegramBotService.sendTransferRejectedNotice(123456L, appointment, "no encontré el depósito", "http://localhost:20000/reservar/x");

        verify(restTemplate).postForObject(
                contains("sendMessage"),
                argThat((Map<String, Object> req) -> {
                    String text = (String) req.get("text");
                    return text.contains("Reserva rechazada")
                            && text.contains("Corte de pelo")
                            && text.contains("motivo: no encontré el depósito")
                            && text.contains("http://localhost:20000/reservar/x");
                }),
                eq(Map.class)
        );
    }

    @Test
    void sendTransferRejectedNoticeOmitsReasonWhenBlank() {
        Appointment appointment = createMockAppointment();
        when(restTemplate.postForObject(contains("sendMessage"), any(), eq(Map.class)))
                .thenReturn(Map.of("ok", true));

        telegramBotService.sendTransferRejectedNotice(123456L, appointment, "   ", "http://localhost:20000/reservar/x");

        verify(restTemplate).postForObject(
                contains("sendMessage"),
                argThat((Map<String, Object> req) -> {
                    String text = (String) req.get("text");
                    return !text.contains("motivo:");
                }),
                eq(Map.class)
        );
    }

    // ==================== HELPER METHODS ====================

    private Appointment createMockAppointment() {
        CatalogService service = new CatalogService();
        service.setId(1L);
        service.setName("Corte de pelo");

        Employee employee = new Employee();
        employee.setId(1L);
        employee.setName("Carlos");

        Appointment appointment = new Appointment();
        appointment.setId(1L);
        appointment.setCatalogService(service);
        appointment.setEmployee(employee);
        appointment.setDate(LocalDate.of(2026, 6, 1));
        appointment.setStartTime(LocalTime.of(10, 0));
        appointment.setEndTime(LocalTime.of(10, 30));
        appointment.setClientName("Juan");
        appointment.setClientEmail("juan@test.com");

        return appointment;
    }
}
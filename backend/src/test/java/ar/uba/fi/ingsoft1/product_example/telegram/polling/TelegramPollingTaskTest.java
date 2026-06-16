package ar.uba.fi.ingsoft1.product_example.telegram.polling;

import ar.uba.fi.ingsoft1.product_example.telegram.client.TelegramApiClient;
import ar.uba.fi.ingsoft1.product_example.telegram.command.CommandHandler;
import ar.uba.fi.ingsoft1.product_example.telegram.dto.TelegramChatDTO;
import ar.uba.fi.ingsoft1.product_example.telegram.dto.TelegramMessageDTO;
import ar.uba.fi.ingsoft1.product_example.telegram.dto.TelegramUpdateDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TelegramPollingTaskTest {

    @Mock
    private TelegramApiClient apiClient;

    @Mock
    private CommandHandler commandHandler;

    @InjectMocks
    private TelegramPollingTask pollingTask;

    @Test
    void pollTelegramUpdatesDelegatesToCommandHandlerWhenTextIsPresent() {
        TelegramUpdateDTO update = new TelegramUpdateDTO(
                1L,
                new TelegramMessageDTO(100L, new TelegramChatDTO(123456L), "/start token")
        );

        when(apiClient.getUpdates(anyLong())).thenReturn(List.of(update));

        pollingTask.pollTelegramUpdates();

        verify(commandHandler).handle(123456L, "/start token");
    }

    @Test
    void pollTelegramUpdatesHandlesEmptyUpdatesList() {
        when(apiClient.getUpdates(anyLong())).thenReturn(List.of());

        assertDoesNotThrow(() -> pollingTask.pollTelegramUpdates());
        verify(commandHandler, never()).handle(anyLong(), anyString());
    }

    @Test
    void pollTelegramUpdatesHandlesNullMessageGracefully() {
        TelegramUpdateDTO updateWithoutMessage = new TelegramUpdateDTO(2L, null);

        when(apiClient.getUpdates(anyLong())).thenReturn(List.of(updateWithoutMessage));

        assertDoesNotThrow(() -> pollingTask.pollTelegramUpdates());
        verify(commandHandler, never()).handle(anyLong(), anyString());
    }

    @Test
    void pollTelegramUpdatesHandlesMessageWithoutTextGracefully() {
        TelegramUpdateDTO updateWithoutText = new TelegramUpdateDTO(
                3L,
                new TelegramMessageDTO(101L, new TelegramChatDTO(123456L), null)
        );

        when(apiClient.getUpdates(anyLong())).thenReturn(List.of(updateWithoutText));

        assertDoesNotThrow(() -> pollingTask.pollTelegramUpdates());
        verify(commandHandler, never()).handle(anyLong(), anyString());
    }

    @Test
    void pollTelegramUpdatesHandlesExceptionDuringFetch() {
        when(apiClient.getUpdates(anyLong())).thenThrow(new RuntimeException("Connection refused"));

        // We ensure that the @Scheduled task does not crash the application due to a network error.
        assertDoesNotThrow(() -> pollingTask.pollTelegramUpdates());
        verify(commandHandler, never()).handle(anyLong(), anyString());
    }
}
package ar.uba.fi.ingsoft1.product_example.telegram.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record TelegramMessageDTO(
        @JsonProperty("message_id") long messageId,
        TelegramChatDTO chat,
        String text
) {}
package ar.uba.fi.ingsoft1.product_example.telegram.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record TelegramUpdateDTO(
        @JsonProperty("update_id") long updateId,
        TelegramMessageDTO message
) {}
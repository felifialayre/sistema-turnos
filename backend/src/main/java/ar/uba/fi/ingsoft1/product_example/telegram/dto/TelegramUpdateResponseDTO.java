package ar.uba.fi.ingsoft1.product_example.telegram.dto;

import java.util.List;

public record TelegramUpdateResponseDTO(boolean ok, List<TelegramUpdateDTO> result) {
}
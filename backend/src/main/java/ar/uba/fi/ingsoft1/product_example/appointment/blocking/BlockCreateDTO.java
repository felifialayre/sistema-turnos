package ar.uba.fi.ingsoft1.product_example.appointment.blocking;

import java.time.LocalDate;
import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonFormat;

import jakarta.validation.constraints.NotNull;

public record BlockCreateDTO(
        @NotNull LocalDate date,
        @JsonFormat(pattern = "HH:mm") LocalTime startTime,
        @JsonFormat(pattern = "HH:mm") LocalTime endTime,
        String reason,
        Long employeeId
) {
    public boolean isFullDay() {
        return startTime == null && endTime == null;
    }
}

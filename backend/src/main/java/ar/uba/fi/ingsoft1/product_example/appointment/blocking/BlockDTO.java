package ar.uba.fi.ingsoft1.product_example.appointment.blocking;

import java.time.LocalDate;
import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonFormat;

public record BlockDTO(
        Long id,
        LocalDate date,
        @JsonFormat(pattern = "HH:mm") LocalTime startTime,
        @JsonFormat(pattern = "HH:mm") LocalTime endTime,
        Long employeeId,
        String employeeName,
        String reason,
        boolean fullDay
) {
    public static BlockDTO from(Block b) {
        return new BlockDTO(
                b.getId(),
                b.getDate(),
                b.getStartTime(),
                b.getEndTime(),
                b.getEmployee() != null ? b.getEmployee().getId() : null,
                b.getEmployee() != null ? b.getEmployee().getName() : null,
                b.getReason(),
                b.isFullDay()
        );
    }
}

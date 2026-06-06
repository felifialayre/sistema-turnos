package ar.uba.fi.ingsoft1.product_example.appointment.blocking.timerange;

import java.time.LocalDate;
import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonFormat;

public record BlockedTimeRangeDTO(
        Long id,
        LocalDate date,
        @JsonFormat(pattern = "HH:mm") LocalTime startTime,
        @JsonFormat(pattern = "HH:mm") LocalTime endTime,
        Long employeeId,
        String employeeName,
        String reason
) {
    public static BlockedTimeRangeDTO from(BlockedTimeRange b) {
        return new BlockedTimeRangeDTO(
                b.getId(),
                b.getDate(),
                b.getStartTime(),
                b.getEndTime(),
                b.getEmployee() != null ? b.getEmployee().getId() : null,
                b.getEmployee() != null ? b.getEmployee().getName() : null,
                b.getReason()
        );
    }
}

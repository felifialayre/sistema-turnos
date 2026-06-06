package ar.uba.fi.ingsoft1.product_example.appointment.booking;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record SlotHoldDTO(
    String token,
    Long employeeId,
    LocalDate date,
    LocalTime startTime,
    LocalTime endTime,
    long expiresInSeconds
) {
    public static SlotHoldDTO from(SlotHold hold) {
        long secondsLeft = Math.max(0, Duration.between(LocalDateTime.now(), hold.getExpiresAt()).getSeconds());
        return new SlotHoldDTO(
            hold.getToken(),
            hold.getEmployee() != null ? hold.getEmployee().getId() : null,
            hold.getDate(),
            hold.getStartTime(),
            hold.getEndTime(),
            secondsLeft
        );
    }
}

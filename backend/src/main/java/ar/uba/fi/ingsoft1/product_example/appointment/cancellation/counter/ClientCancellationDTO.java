package ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter;
import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record ClientCancellationDTO(
        Long appointmentId,
        LocalDate date,
        LocalTime startTime,
        LocalTime endTime,
        String serviceName,
        String cancelledBy,
        String cancellationReason,
        LocalDateTime cancelledAt
) {
    public static ClientCancellationDTO from(Appointment a) {
        return new ClientCancellationDTO(
                a.getId(),
                a.getDate(),
                a.getStartTime(),
                a.getEndTime(),
                a.getCatalogService() != null ? a.getCatalogService().getName() : null,
                a.getCancelledBy() == null ? "SYSTEM" : a.getCancelledBy(),
                a.getCancellationReason(),
                a.getCancelledAt()
        );
    }
}

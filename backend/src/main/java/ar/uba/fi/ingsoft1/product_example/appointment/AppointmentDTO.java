package ar.uba.fi.ingsoft1.product_example.appointment;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record AppointmentDTO(
    Long id,
    Long catalogServiceId,
    String serviceName,
    Long employeeId,
    String employeeName,
    LocalDate date,
    LocalTime startTime,
    LocalTime endTime,
    String clientName,
    String clientEmail,
    String clientPhone,
    String internalNote,
    Boolean createdManually,
    Boolean cancelled,
    String cancellationReason,
    LocalDateTime cancelledAt
) {
    public static AppointmentDTO from(Appointment a) {
        return new AppointmentDTO(
            a.getId(),
            a.getCatalogService().getId(),
            a.getCatalogService().getName(),
            a.getEmployee() != null ? a.getEmployee().getId() : null,
            a.getEmployee() != null ? a.getEmployee().getName() : null,
            a.getDate(),
            a.getStartTime(),
            a.getEndTime(),
            a.getClientName(),
            a.getClientEmail(),
            a.getClientPhone(),
            a.getInternalNote(),
            a.getCreatedManually(),
            a.getCancelled() != null ? a.getCancelled() : false,
            a.getCancellationReason(),
            a.getCancelledAt()
        );
    }
}

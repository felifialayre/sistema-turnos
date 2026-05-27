package ar.uba.fi.ingsoft1.product_example.appointment;

import java.math.BigDecimal;
import java.math.RoundingMode;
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
    String clientLastName,
    String clientEmail,
    String clientPhone,
    String internalNote,
    Boolean createdManually,
    Boolean cancelled,
    String cancellationReason,
    LocalDateTime cancelledAt,
    Boolean depositRequired,
    String depositAmount,
    Boolean depositRefundable
) {
    public static AppointmentDTO from(Appointment a) {
        var service = a.getCatalogService();
        Boolean depositRequired = service.getDepositRequired();
        String depositAmount = null;
        if (Boolean.TRUE.equals(depositRequired) && service.getDepositPercentage() != null) {
            depositAmount = service.getPrice()
                    .multiply(service.getDepositPercentage())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                    .toPlainString();
        }
        return new AppointmentDTO(
            a.getId(),
            service.getId(),
            service.getName(),
            a.getEmployee() != null ? a.getEmployee().getId() : null,
            a.getEmployee() != null ? a.getEmployee().getName() : null,
            a.getDate(),
            a.getStartTime(),
            a.getEndTime(),
            a.getClientName(),
            a.getClientLastName(),
            a.getClientEmail(),
            a.getClientPhone(),
            a.getInternalNote(),
            a.getCreatedManually(),
            a.getCancelled() != null ? a.getCancelled() : false,
            a.getCancellationReason(),
            a.getCancelledAt(),
            depositRequired,
            depositAmount,
            service.getDepositRefundable()
        );
    }
}

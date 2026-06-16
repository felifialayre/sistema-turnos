package ar.uba.fi.ingsoft1.product_example.appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.RefundCalculator;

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
    Boolean depositRefundable,
    PaymentStatus paymentStatus,
    String amountPaid,
    String amountRemaining,
    PaymentMethod paymentMethod,
    String refundAmount,
    String previewRefundAmount,
    Integer cancellationWindowHours
) {
    public static AppointmentDTO from(Appointment a) {
        return from(a, null, null);
    }

    public static AppointmentDTO from(Appointment a, RefundCalculator refundCalculator, LocalDateTime now) {
        var service = a.getCatalogService();
        
        Boolean depositRequired = false;
        String depositAmount = "0.00";
        Boolean depositRefundable = false;
        String serviceName = "Servicio no especificado";
        Long serviceId = null;
        BigDecimal price = BigDecimal.ZERO;

        if (service != null) {
            serviceId = service.getId();
            serviceName = service.getName();
            depositRequired = service.getDepositRequired() != null ? service.getDepositRequired() : false;
            price = service.getPrice() == null ? BigDecimal.ZERO : service.getPrice();

            if (Boolean.TRUE.equals(depositRequired)) {
                depositRefundable = service.getDepositRefundable() != null ? service.getDepositRefundable() : false;
                if (service.getDepositPercentage() != null) {
                    depositAmount = price
                            .multiply(service.getDepositPercentage())
                            .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                            .toPlainString();
                }
            } else {
                depositAmount = null;
                depositRefundable = null;
            }
        }

        BigDecimal paid = a.getAmountPaid() == null ? BigDecimal.ZERO : a.getAmountPaid();
        BigDecimal remaining = price.subtract(paid).max(BigDecimal.ZERO);

        String refundAmountStr = a.getRefundAmount() == null ? null : a.getRefundAmount().toPlainString();
        String previewRefundStr = null;
        if (refundCalculator != null && now != null && !Boolean.TRUE.equals(a.getCancelled())) {
            previewRefundStr = refundCalculator.calculate(a, now).toPlainString();
        }
        Integer windowHours = service != null ? service.getCancellationWindowHours() : null;

        return new AppointmentDTO(
            a.getId(),
            serviceId,
            serviceName,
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
            depositRefundable,
            a.getPaymentStatus() == null ? PaymentStatus.NONE : a.getPaymentStatus(),
            paid.toPlainString(),
            remaining.toPlainString(),
            a.getPaymentMethod(),
            refundAmountStr,
            previewRefundStr,
            windowHours
        );
    }
}
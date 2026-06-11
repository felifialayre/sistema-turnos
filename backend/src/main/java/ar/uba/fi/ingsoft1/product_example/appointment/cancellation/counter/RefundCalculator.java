package ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter;
import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.PaymentStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;

@Service
public class RefundCalculator {

    public static final int DEFAULT_WINDOW_HOURS = 24;

    public BigDecimal calculate(Appointment appointment, LocalDateTime now) {
        if (appointment == null) return BigDecimal.ZERO;

        PaymentStatus status = appointment.getPaymentStatus();
        BigDecimal paid = appointment.getAmountPaid() == null ? BigDecimal.ZERO : appointment.getAmountPaid();

        if (status == null || status == PaymentStatus.NONE) {
            return BigDecimal.ZERO;
        }

        boolean within = withinWindow(appointment, now);
        CatalogService svc = appointment.getCatalogService();
        BigDecimal deposit = computeDepositAmount(svc);

        if (status == PaymentStatus.DEPOSIT_PAID) {
            boolean refundable = svc != null && Boolean.TRUE.equals(svc.getDepositRefundable());
            if (within && refundable) return paid;
            return BigDecimal.ZERO;
        }

        if (status == PaymentStatus.FULL_PAID) {
            if (within) return paid;
            BigDecimal refund = paid.subtract(deposit);
            return refund.signum() < 0 ? BigDecimal.ZERO : refund;
        }
        return BigDecimal.ZERO;
    }

    public boolean withinWindow(Appointment appointment, LocalDateTime now) {
        if (appointment == null || appointment.getDate() == null || appointment.getStartTime() == null) {
            return false;
        }
        int hours = resolveWindowHours(appointment.getCatalogService());
        LocalDateTime deadline = LocalDateTime.of(appointment.getDate(), appointment.getStartTime()).minusHours(hours);
        return now.isBefore(deadline);
    }

    private int resolveWindowHours(CatalogService service) {
        if (service != null && service.getCancellationWindowHours() != null) {
            return service.getCancellationWindowHours();
        }
        return DEFAULT_WINDOW_HOURS;
    }

    private BigDecimal computeDepositAmount(CatalogService service) {
        if (service == null
                || !Boolean.TRUE.equals(service.getDepositRequired())
                || service.getDepositPercentage() == null
                || service.getPrice() == null) {
            return BigDecimal.ZERO;
        }
        return service.getPrice()
                .multiply(service.getDepositPercentage())
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }
}

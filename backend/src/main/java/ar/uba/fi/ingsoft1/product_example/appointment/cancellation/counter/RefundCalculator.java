package ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter;
import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

import org.springframework.stereotype.Service;

import ar.uba.fi.ingsoft1.product_example.catalog.CatalogService;

/**
 * Calcula cuánto le corresponde de reembolso al cliente al cancelar un turno.
 *
 * Reglas (acordadas con Aylén el 2026-05-31):
 *  - paymentStatus NONE → siempre $0 (no pagó nada).
 *  - paymentStatus DEPOSIT_PAID → si dentro de ventana Y el servicio es depositRefundable → devuelve la seña; si no, $0.
 *  - paymentStatus FULL_PAID → si dentro de ventana → devuelve TODO lo pagado; si fuera de ventana → devuelve (total - seña), o sea el prestador se queda con la seña como penalidad.
 *  - Si el servicio no tiene cancellationWindowHours configurado, se usa el default global de 24h.
 *  - "Dentro de ventana" significa que ahora() es estrictamente anterior a (fecha+hora del turno) - ventana.
 */
@Service
public class RefundCalculator {

    public static final int DEFAULT_WINDOW_HOURS = 24;

    public BigDecimal calculate(Appointment appointment, LocalDateTime now) {
        if (appointment == null) return BigDecimal.ZERO;

        String status = appointment.getPaymentStatus();
        BigDecimal paid = appointment.getAmountPaid() == null ? BigDecimal.ZERO : appointment.getAmountPaid();

        if ("NONE".equals(status) || status == null) {
            return BigDecimal.ZERO;
        }

        boolean within = withinWindow(appointment, now);
        CatalogService svc = appointment.getCatalogService();
        BigDecimal deposit = computeDepositAmount(svc);

        if ("DEPOSIT_PAID".equals(status)) {
            boolean refundable = svc != null && Boolean.TRUE.equals(svc.getDepositRefundable());
            if (within && refundable) return paid;
            return BigDecimal.ZERO;
        }

        if ("FULL_PAID".equals(status)) {
            if (within) return paid;
            // Fuera de ventana: el prestador se queda con la seña como penalidad.
            BigDecimal refund = paid.subtract(deposit);
            return refund.signum() < 0 ? BigDecimal.ZERO : refund;
        }

        // Cualquier otro estado (ej. PENDING) → no devolvemos por ahora.
        return BigDecimal.ZERO;
    }

    /** True si todavía estamos antes del corte de cancelación con reembolso. */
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
